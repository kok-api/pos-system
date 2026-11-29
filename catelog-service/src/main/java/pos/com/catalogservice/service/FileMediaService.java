package pos.com.catalogservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import pos.com.catalogservice.entity.FileMediaEntity;
import pos.com.catalogservice.repository.FileMediaRepository;
import pos.com.common.constant.MessageConstant;
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.BadRequestException;
import pos.com.common.exception.httpstatus.InternalServerError;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.common.service.BaseService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileMediaService extends BaseService {

    private static final Logger log = LoggerFactory.getLogger(FileMediaService.class);
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final long MAX_IMAGE_SIZE = 5L * 1024 * 1024;

    private final FileMediaRepository repository;
    private final Path uploadDirectory;
    private final String publicBaseUri;

    public FileMediaService(
            FileMediaRepository repository,
            @Value("${spring.file-upload.server-path:./uploads}") String serverPath,
            @Value("${spring.file-upload.base-uri}") String baseUri
    ) {
        this.repository = repository;
        this.uploadDirectory = Path.of(serverPath).toAbsolutePath().normalize();
        this.publicBaseUri = baseUri.replaceAll("/+$", "");
    }

    @Transactional
    public StructureRS upload(MultipartFile file) {
        FileMediaEntity saved = store(file);
        return response(HttpStatus.CREATED, "Image uploaded successfully", new UploadResponse(
                saved.getId(), saved.getFileName(), saved.getFileType(), saved.getFilePath(), saved.getFileSize()
        ));
    }

    @Transactional
    public FileMediaEntity store(MultipartFile file) {
        String extension = validate(file);
        String fileName = UUID.randomUUID() + "." + extension;
        Path target = uploadDirectory.resolve(fileName).normalize();
        if (!target.startsWith(uploadDirectory)) {
            throw new BadRequestException("Invalid file name");
        }

        try {
            Files.createDirectories(uploadDirectory);
            Files.createFile(target);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        deleteUpload(target);
                    }
                }
            });
            try (var input = file.getInputStream(); var output = Files.newOutputStream(target)) {
                input.transferTo(output);
            }

            FileMediaEntity media = new FileMediaEntity();
            media.setFileName(fileName);
            media.setFileType(file.getContentType());
            media.setFilePath(publicBaseUri + "/" + fileName);
            media.setFileSize(file.getSize());
            return repository.save(media);
        } catch (IOException exception) {
            throw new InternalServerError("Could not store uploaded image");
        }
    }

    @Transactional(readOnly = true)
    public FileMediaEntity requireImage(Long id) {
        return repository.findById(id)
                .filter(media -> !media.isDeleted())
                .orElseThrow(() -> new NotFoundException(MessageConstant.FileMedia.NOT_FOUND));
    }

    private void deleteUpload(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            log.warn("Could not remove rolled-back upload {}", path, exception);
        }
    }

    @Transactional(readOnly = true)
    public Resource get(String fileName) {
        if (!StringUtils.hasText(fileName) || !fileName.matches("[a-fA-F0-9-]+\\.(jpg|jpeg|png|gif|webp)")) {
            throw new NotFoundException("Image not found");
        }
        Path file = uploadDirectory.resolve(fileName).normalize();
        if (!file.startsWith(uploadDirectory) || !Files.isRegularFile(file)) {
            throw new NotFoundException("Image not found");
        }
        return new FileSystemResource(file);
    }

    public MediaType contentType(String fileName) {
        String extension = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return switch (extension) {
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG;
            case "png" -> MediaType.IMAGE_PNG;
            case "gif" -> MediaType.IMAGE_GIF;
            case "webp" -> MediaType.parseMediaType("image/webp");
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }

    private String validate(MultipartFile file) {
        if (file == null || file.isEmpty() || !StringUtils.hasText(file.getOriginalFilename())) {
            throw new BadRequestException("An image file is required");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BadRequestException("Image must not exceed 5 MB");
        }
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        if (extension == null || !ALLOWED_EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Supported image formats are JPG, PNG, GIF, and WEBP");
        }
        if (!contentType(file.getOriginalFilename()).toString().equalsIgnoreCase(file.getContentType())) {
            throw new BadRequestException("Image type must match the file extension");
        }
        return extension.toLowerCase(Locale.ROOT);
    }

    private record UploadResponse(Long id, String fileName, String fileType, String filePath, long fileSize) { }
}
