package pos.com.userservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import pos.com.common.exception.httpstatus.BadRequestException;
import pos.com.common.exception.httpstatus.NotFoundException;
import pos.com.userservice.entity.UserEntity;
import pos.com.userservice.entity.UserProfileImageEntity;
import pos.com.userservice.repository.UserProfileImageRepository;
import pos.com.userservice.repository.UserRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserProfileImageServiceTests {

    private static final long USER_ID = 42L;
    private static final String IMAGE_BASE = "http://localhost:8081/api/v1/users/files";
    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII=");

    @TempDir
    private Path uploads;
    @Mock
    private UserProfileImageRepository images;
    @Mock
    private UserRepository users;

    private UserProfileImageService service;

    @BeforeEach
    void setUp() {
        service = new UserProfileImageService(images, new UserLookup(users), uploads.toString(), IMAGE_BASE + "/");
    }

    @Test
    void rejectsOversizedUploadsBeforeReadingOrSavingTheFile() throws Exception {
        MultipartFile oversized = mock(MultipartFile.class);
        when(oversized.getSize()).thenReturn(5L * 1024 * 1024 + 1);

        assertThatThrownBy(() -> service.store(USER_ID, oversized))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Image must not exceed 5 MB");
        verifyNoInteractions(images);
        try (var files = Files.list(uploads)) {
            assertThat(files).isEmpty();
        }
    }

    @Test
    void rejectsDeclaredTypesThatDoNotMatchTheExtension() {
        var upload = new MockMultipartFile("file", "profile.png", MediaType.IMAGE_JPEG_VALUE, PNG);

        assertThatThrownBy(() -> service.store(USER_ID, upload))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Image type must match the file extension");
        verifyNoInteractions(images);
    }

    @Test
    void removesTheStoredFileWhenTheTransactionRollsBack() throws Exception {
        var upload = new MockMultipartFile("file", "PROFILE.PNG", MediaType.IMAGE_PNG_VALUE, PNG);
        when(images.save(any(UserProfileImageEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TransactionSynchronizationManager.initSynchronization();
        Path stored;
        try {
            var image = service.store(USER_ID, upload);
            stored = uploads.resolve(image.getFileName());
            assertThat(image.getUserId()).isEqualTo(USER_ID);
            assertThat(image.getFileType()).isEqualTo(MediaType.IMAGE_PNG_VALUE);
            assertThat(image.getFilePath()).isEqualTo(IMAGE_BASE + "/" + image.getFileName());
            assertThat(Files.readAllBytes(stored)).isEqualTo(PNG);
            for (var synchronization : TransactionSynchronizationManager.getSynchronizations()) {
                synchronization.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            }
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
        assertThat(stored).doesNotExist();
    }

    @Test
    void deniesAnImageDownloadAfterItsOwnerIsDeleted() throws Exception {
        var owner = new UserEntity();
        owner.markDeleted("test");
        var image = new UserProfileImageEntity();
        image.setUserId(USER_ID);
        image.setFileName("profile.png");
        image.setFileType(MediaType.IMAGE_PNG_VALUE);
        Files.write(uploads.resolve(image.getFileName()), PNG);
        when(images.findByFileNameAndDeletedAtIsNull(image.getFileName())).thenReturn(Optional.of(image));
        when(users.findById(USER_ID)).thenReturn(Optional.of(owner));

        assertThatThrownBy(() -> service.get(image.getFileName())).isInstanceOf(NotFoundException.class);
    }
}
