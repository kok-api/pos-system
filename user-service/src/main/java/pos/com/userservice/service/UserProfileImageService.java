package pos.com.userservice.service;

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
import pos.com.common.dto.StructureRS;
import pos.com.common.exception.httpstatus.BadRequestException;
import pos.com.common.exception.httpstatus.InternalServerError;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.common.service.BaseService;
import pos.com.userservice.entity.UserProfileImageEntity;
import pos.com.userservice.repository.UserProfileImageRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserProfileImageService extends BaseService {

    private static final Logger log = LoggerFactory.getLogger(UserProfileImageService.class);
    private static final long MAX_IMAGE_SIZE = 5L * 1024 * 1024;

    private final UserProfileImageRepository repository;
    private final UserLookup userLookup;
    private final Path directory;
    private final String baseUri;

    public UserProfileImageService(
            UserProfileImageRepository repository,
            UserLookup userLookup,
            @Value("${file-upload.server-path}") String serverPath,
            @Value("${file-upload.base-uri}") String baseUri
    ) {
        this.repository = repository;
        this.userLookup = userLookup;
        this.directory = Path.of(serverPath).toAbsolutePath().normalize();
        this.baseUri = baseUri.replaceAll("/+$", "");
    }

    @Transactional
    public StructureRS upload(Long userId, MultipartFile file) {
        userLookup.requireActiveForUpdate(userId);
        var image = store(userId, file);
        return response(HttpStatus.CREATED, "Image uploaded successfully",
                new ImageUpload(image.getId(), image.getFileName(), image.getFileType(), image.getFilePath(), image.getFileSize()));
    }

    UserProfileImageEntity store(Long userId, MultipartFile file) {
        String extension = validate(file);
        String fileName = UUID.randomUUID() + "." + extension;
        Path target = directory.resolve(fileName);
        try {
            Files.createDirectories(directory);
            try (var input = file.getInputStream();
                 var output = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) {
                            deleteUpload(target);
                        }
                    }
                });
                input.transferTo(output);
            }
        } catch (IOException exception) {
            log.warn("Could not write profile image {}", fileName, exception);
            throw new InternalServerError("Could not store uploaded image");
        }

        var image = new UserProfileImageEntity();
        image.setUserId(userId);
        image.setFileName(fileName);
        image.setFileType(mediaType(extension));
        image.setFilePath(baseUri + "/" + fileName);
        image.setFileSize(file.getSize());
        return repository.save(image);
    }

    Optional<UserProfileImageEntity> findOwnedImage(Long userId, Long imageId) {
        return repository.findByIdAndUserIdAndDeletedAtIsNull(imageId, userId);
    }

    @Transactional(readOnly = true)
    public ImageDownload get(String fileName) {
        var image = repository.findByFileNameAndDeletedAtIsNull(fileName)
                .orElseThrow(() -> new NotFoundException("Image not found"));
        userLookup.requireActive(image.getUserId());
        Path file = directory.resolve(image.getFileName()).normalize();
        if (!file.startsWith(directory) || !Files.isRegularFile(file)) {
            throw new NotFoundException("Image not found");
        }
        return new ImageDownload(new FileSystemResource(file), MediaType.parseMediaType(image.getFileType()));
    }

    private String validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("An image file is required");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BadRequestException("Image must not exceed 5 MB");
        }
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        extension = extension == null ? "" : extension.toLowerCase(Locale.ROOT);
        if (!mediaType(extension).equalsIgnoreCase(file.getContentType())) {
            throw new BadRequestException("Image type must match the file extension");
        }
        try (var input = file.getInputStream()) {
            String header = HexFormat.of().formatHex(input.readNBytes(12));
            boolean matches = switch (extension) {
                case "jpg", "jpeg" -> header.startsWith("ffd8ff");
                case "png" -> header.startsWith("89504e470d0a1a0a");
                case "gif" -> header.startsWith("474946383761") || header.startsWith("474946383961");
                case "webp" -> header.length() == 24 && header.startsWith("52494646") && header.endsWith("57454250");
                default -> false;
            };
            if (!matches) {
                throw new BadRequestException("Image content must match the file extension");
            }
        } catch (IOException exception) {
            throw new BadRequestException("Could not read the uploaded image");
        }
        return extension;
    }

    private String mediaType(String extension) {
        return switch (extension) {
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG_VALUE;
            case "png" -> MediaType.IMAGE_PNG_VALUE;
            case "gif" -> MediaType.IMAGE_GIF_VALUE;
            case "webp" -> "image/webp";
            default -> throw new BadRequestException("Supported image formats are JPG, PNG, GIF, and WebP");
        };
    }

    private void deleteUpload(Path target) {
        try {
            Files.deleteIfExists(target);
        } catch (IOException exception) {
            log.warn("Could not remove rolled-back profile image {}", target.getFileName(), exception);
        }
    }

    public record ImageUpload(Long id, String fileName, String fileType, String filePath, long fileSize) { }

    public record ImageDownload(Resource content, MediaType mediaType) { }
}
