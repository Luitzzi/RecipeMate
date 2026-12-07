package de.example.backend.image;

import de.example.backend.entity.image.ImageEntity;
import de.example.backend.entity.image.ImageEntity.ImageUploadStatus;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.ImageRepository;
import de.example.backend.service.image_storage.ImageStorageService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.S3Error;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * The garbage collector removes DELETED images and expired RESERVED images, and keeps all others.
 */
@SpringBootTest
@Transactional
public class ImageGarbageCollectorTest {

    @Autowired
    private ImageStorageService imageStorageService;

    @Autowired
    private ImageRepository imageRepository;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private S3Client s3Client;

    private UserEntity user;

    @BeforeEach
    void setUp() {
        user = new UserEntity(UUID.randomUUID());
        entityManager.persist(user);
        when(s3Client.deleteObjects(any(Consumer.class))).thenReturn(DeleteObjectsResponse.builder().build());
    }

    @Test
    void removesDeletedAndExpiredImagesAndKeepsOthers() {
        persistImage("deleted", Instant.now(), ImageUploadStatus.DELETED);
        persistImage("expired", Instant.now().minus(Duration.ofHours(25)), ImageUploadStatus.RESERVED);
        persistImage("fresh", Instant.now(), ImageUploadStatus.RESERVED);
        persistImage("active", Instant.now().minus(Duration.ofDays(30)), ImageUploadStatus.ACTIVE);

        imageStorageService.imageGarbageCollector();
        entityManager.flush();
        entityManager.clear();

        assertThat(imageRepository.findByKey("deleted")).isEmpty();
        assertThat(imageRepository.findByKey("expired")).isEmpty();
        assertThat(imageRepository.findByKey("fresh")).isPresent();
        assertThat(imageRepository.findByKey("active")).isPresent();
    }

    @Test
    void keepsImageThatCouldNotBeDeletedInStorage() {
        persistImage("deleted", Instant.now(), ImageUploadStatus.DELETED);
        when(s3Client.deleteObjects(any(Consumer.class))).thenReturn(DeleteObjectsResponse.builder()
                .errors(S3Error.builder().key("deleted").build())
                .build());

        imageStorageService.imageGarbageCollector();
        entityManager.flush();
        entityManager.clear();

        assertThat(imageRepository.findByKey("deleted")).isPresent();
    }

    private void persistImage(String key, Instant createdAt, ImageUploadStatus status) {
        entityManager.persist(new ImageEntity(user, createdAt, key, status));
    }
}
