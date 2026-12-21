package de.example.backend.service.image_storage;

import de.example.backend.boundary.dto.image_storage.ImageUrlUiDTO;
import de.example.backend.entity.image.ImageEntity;
import de.example.backend.entity.user.UserEntity;
import de.example.backend.repository.ImageRepository;
import de.example.backend.service.AccessGuard;
import de.example.backend.service.InlineImage;
import de.example.backend.service.exception.NotFoundException;
import de.example.backend.service.exception.image.InvalidImageException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.ListUtils;
import org.apache.commons.collections4.SetUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.S3Error;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URL;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageStorageService {

    @Value("${s3.bucket}")
    private String bucketName;

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Duration UPLOAD_TTL = Duration.ofMinutes(5);
    private static final Duration DOWNLOAD_TTL = Duration.ofMinutes(15);
    private static final long MAX_IMAGE_SIZE_BYTES = 10L * 1024 * 1024;
    private static final int IMAGE_DELETION_MAX_BATCH_SIZE = 1000;

    private final ImageRepository imageRepository;
    private final S3Client s3Client;
    private final S3Presigner presigner;
    private final AccessGuard accessGuard;

    public ImageUrlUiDTO createUploadUrl(String contentType, UserEntity user) {
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Content type %s is not allowed".formatted(contentType));
        }

        String key = createKey(user);

        PutObjectPresignRequest putRequest = PutObjectPresignRequest.builder()
                .signatureDuration(UPLOAD_TTL)
                .putObjectRequest(request -> request
                        .bucket(bucketName)
                        .key(key)
                        .contentType(contentType))
                .build();
        URL presignedUploadURL = presigner.presignPutObject(putRequest)
                .url();
        persistReservedImage(key, user);
        return new ImageUrlUiDTO(key, presignedUploadURL.toString());
    }

    /**
     * Uploads an image created by the backend (e.g. a crop of an analysed image)
     * and reserves it like a presigned upload.
     *
     * @return Key of the stored image
     */
    public String storeImage(byte[] data, String contentType, UserEntity user) {
        if (!ALLOWED_TYPES.contains(contentType))
            throw new IllegalArgumentException("Content type %s is not allowed".formatted(contentType));
        if (data.length > MAX_IMAGE_SIZE_BYTES)
            throw new IllegalArgumentException("Image exceeds the maximum size");

        String key = createKey(user);
        // Reserve first: if the upload fails, the garbage collection removes the row
        persistReservedImage(key, user);
        s3Client.putObject(
                request -> request
                        .bucket(bucketName)
                        .key(key)
                        .contentType(contentType),
                RequestBody.fromBytes(data));
        return key;
    }

    /**
     * Copies images the user can view, e.g. the images of a public recipe.
     * Each copy is a new reserved image of the user, so it is attached like an upload.
     * Copies that are never attached are removed by the garbage collector.
     *
     * @return Key of the copy by key of the original, in the order of the keys
     * @throws NotFoundException                                      If an image does not exist
     * @throws de.example.backend.service.exception.NoAccessException If the user cannot view an image
     */
    public Map<String, String> copyImages(Collection<String> keys, UserEntity user) {
        Set<String> distinctKeys = new LinkedHashSet<>(keys);
        if (distinctKeys.isEmpty())
            return Map.of();

        Set<ImageEntity> images = imageRepository.findAllByKeyIn(distinctKeys);
        if (images.size() != distinctKeys.size())
            throw new NotFoundException("Images " + distinctKeys);
        images.forEach(image -> accessGuard.assertCanView(image, user));

        Map<String, String> copiedKeys = new LinkedHashMap<>();
        distinctKeys.forEach(key -> {
            String copiedImageKey = copyImage(key, user);
            copiedKeys.put(key, copiedImageKey);
        });
        return copiedKeys;
    }

    private String copyImage(String sourceKey, UserEntity user) {
        String key = createKey(user);
        // Reserve first: if the copy fails, the garbage collection removes the row
        persistReservedImage(key, user);
        s3Client.copyObject(request -> request
                .sourceBucket(bucketName)
                .sourceKey(sourceKey)
                .destinationBucket(bucketName)
                .destinationKey(key));
        return key;
    }

    /**
     * Loads the reserved (not yet attached) images of the user.
     * Images of other users are treated as not existing.
     * Query form of {@link ImageEntity#isEditableBy(UserEntity)} for unattached images: only the uploader.
     */
    public List<ImageEntity> loadReservedImages(
            List<String> keys, UserEntity user) {
        if (new HashSet<>(keys).size() != keys.size())
            throw new IllegalArgumentException("Duplicate image keys");

        Set<ImageEntity> images = imageRepository
                .findAllByKeyInAndCreatedByAndStatus(
                        keys, user,
                        ImageEntity.ImageUploadStatus.RESERVED);
        if (keys.size() != images.size())
            throw new InvalidImageException("Image[s] in the request does not exist or do not belong to the user");

        keys.forEach(this::verifyUploaded);
        return orderImages(keys, images);
    }

    public ImageEntity loadReservedImage(String key, UserEntity user) {
        return loadReservedImages(List.of(key), user)
                .getFirst();
    }

    private void verifyUploaded(String key) {
        HeadObjectResponse head;
        try {
            head = s3Client.headObject(request -> request
                    .bucket(bucketName)
                    .key(key));
        } catch (S3Exception e) {
            if (e.statusCode() == HttpStatus.NOT_FOUND.value())
                throw new InvalidImageException("Image %s was not uploaded".formatted(key));
            throw e;
        }

        if (!ALLOWED_TYPES.contains(head.contentType()))
            throw new InvalidImageException(
                    "Content type %s of image %s is not allowed".formatted(head.contentType(), key));
        if (head.contentLength() > MAX_IMAGE_SIZE_BYTES)
            throw new InvalidImageException("Image %s exceeds the maximum size".formatted(key));
    }

    private List<ImageEntity> orderImages(
            List<String> orderedKeys,
            Set<ImageEntity> images) {
        Map<String, ImageEntity> imagesByKey = images.stream()
                .collect(Collectors.toMap(
                        ImageEntity::getKey,
                        Function.identity()));
        return orderedKeys.stream()
                .map(imagesByKey::get)
                .toList();
    }

    public ImageUrlUiDTO getDownloadUrl(String key, UserEntity user) {
        ImageEntity image = imageRepository.findByKey(key)
                .orElseThrow(() -> new NotFoundException("Image " + key));
        accessGuard.assertCanView(image, user);
        return new ImageUrlUiDTO(key, presignDownloadUrl(key));
    }

    /**
     * Creates the download urls of many images with one query.
     * Presigning itself runs locally without a request to the storage.
     *
     * @return Presigned download urls by key
     * @throws NotFoundException                                      If an image does not exist
     * @throws de.example.backend.service.exception.NoAccessException If the user cannot view an image
     */
    public Map<String, String> getDownloadUrls(Collection<String> keys, UserEntity user) {
        if (keys.isEmpty())
            return Map.of();

        Set<ImageEntity> images = imageRepository.findAllByKeyIn(keys);
        if (images.size() != new HashSet<>(keys).size())
            throw new NotFoundException("Images " + keys);
        images.forEach(image -> accessGuard.assertCanView(image, user));

        return images.stream()
                .map(ImageEntity::getKey)
                .collect(Collectors.toMap(Function.identity(), this::presignDownloadUrl));
    }

    public List<ImageUrlUiDTO> getSortedDownloadUrls(List<String> keys, UserEntity user) {
        Map<String, String> downloadUrlsByImageKey = getDownloadUrls(keys, user);

        List<ImageUrlUiDTO> downloadUrlsSortedByImageKey = new ArrayList<>();
        for (String key : keys) {
            String downloadUrl = downloadUrlsByImageKey.get(key);
            ImageUrlUiDTO urlUiDTO = new ImageUrlUiDTO(key, downloadUrl);
            downloadUrlsSortedByImageKey.add(urlUiDTO);
        }
        return downloadUrlsSortedByImageKey;
    }

    private String presignDownloadUrl(String key) {
        GetObjectPresignRequest getRequest = GetObjectPresignRequest.builder()
                .signatureDuration(DOWNLOAD_TTL)
                .getObjectRequest(request -> request
                        .bucket(bucketName)
                        .key(key))
                .build();
        URL presignedDownloadURL = presigner.presignGetObject(getRequest).url();
        return presignedDownloadURL.toString();
    }

    /**
     * Loads the image of a public recipe, e.g. to embed it in the newsletter mail.
     * There is no logged-in user, so images of other recipes are treated as not existing.
     */
    @Transactional(readOnly = true)
    public InlineImage loadPublicImage(String key) {
        ImageEntity image = imageRepository.findByKey(key)
                .orElseThrow(() -> new NotFoundException("Image " + key));
        if (image.getRecipe() == null || !image.getRecipe().isPublic())
            throw new NotFoundException("Public image " + key);

        ResponseBytes<GetObjectResponse> object = s3Client.getObjectAsBytes(request -> request
                .bucket(bucketName)
                .key(key));
        return new InlineImage(object.asByteArray(), object.response().contentType());
    }

    private static String createKey(UserEntity user) {
        return "users/%s/%s".formatted(user.getId(), UUID.randomUUID());
    }

    private void persistReservedImage(String key, UserEntity user) {
        ImageEntity reservedImage = new ImageEntity(
                user, Instant.now(), key, ImageEntity.ImageUploadStatus.RESERVED);
        imageRepository.persist(reservedImage);
    }

    /**
     * Delete the images that are no longer needed:
     * images with status RESERVED and createdAt longer than 24 hours in the past
     * and all images with status DELETED.
     * Runs every day at 6 am. Images that could not be deleted are retried in the next run.
     */
    @Scheduled(cron = "0 0 6 * * *", zone = "Europe/Berlin")
    public void imageGarbageCollector() {
        Set<ImageEntity> expiredImages = findExpiredImages();
        Set<ImageEntity> deletedImages = findDeletedImages();

        Set<ImageEntity> imagesToDelete = SetUtils.union(expiredImages, deletedImages);
        if (imagesToDelete.isEmpty()) {
            log.info("Image Garbage-Collector: No images to delete");
            return;
        }

        log.info("Image Garbage-Collector: Deleting expired images: {}", keysOf(expiredImages));
        log.info("Image Garbage-Collector: Deleting images marked as deleted: {}", keysOf(deletedImages));
        deleteInBatches(imagesToDelete);
    }

    /**
     * Reserved images that were not attached to a recipe or folder within 24 hours.
     */
    private Set<ImageEntity> findExpiredImages() {
        return imageRepository.findAllByCreatedAtBeforeAndStatus(
                Instant.now().minus(Duration.ofHours(24)),
                ImageEntity.ImageUploadStatus.RESERVED);
    }

    /**
     * Images that were detached from their recipe or folder.
     */
    private Set<ImageEntity> findDeletedImages() {
        return imageRepository.findAllByStatus(ImageEntity.ImageUploadStatus.DELETED);
    }

    private List<String> keysOf(Set<ImageEntity> images) {
        return images.stream().map(ImageEntity::getKey).toList();
    }

    private void deleteInBatches(Set<ImageEntity> images) {
        ListUtils.partition(List.copyOf(images), IMAGE_DELETION_MAX_BATCH_SIZE)
                .forEach(this::deleteImages);
    }

    private void deleteImages(List<ImageEntity> images) {
        List<ObjectIdentifier> ids = images.stream()
                .map(image -> ObjectIdentifier.builder().key(image.getKey()).build())
                .toList();

        DeleteObjectsResponse deletionResponse = s3Client.deleteObjects(requestBuilder -> requestBuilder
                .bucket(bucketName)
                .delete(delete -> delete
                        .objects(ids)));

        List<ImageEntity> deleted = images;
        if (deletionResponse.hasErrors()) {
            Set<String> errorKeys = deletionResponse.errors().stream()
                    .map(S3Error::key)
                    .collect(Collectors.toSet());

            log.error("""
                    Failed to delete images.
                    Failed keys: {},
                    Errors: {}
                    """, errorKeys, deletionResponse.errors());

            deleted = images.stream()
                    .filter(image -> !errorKeys.contains(image.getKey()))
                    .toList();
        }
        imageRepository.deleteAll(deleted);
    }

    /**
     * Deletes all images of the user (account deletion). The files in the bucket
     * are only deleted after the commit, so a rollback keeps them.
     */
    @Transactional
    public void deleteAllOf(UserEntity user) {
        List<ImageEntity> images = imageRepository.findAllByCreatedBy(user);
        if (images.isEmpty()) {
            return;
        }
        List<String> keys = images.stream().map(ImageEntity::getKey).toList();
        imageRepository.deleteAll(images);
        log.info("Deleted {} images of user {}", keys.size(), user.getId());

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                ListUtils.partition(keys, IMAGE_DELETION_MAX_BATCH_SIZE).forEach(batch -> deleteFiles(batch));
            }
        });
    }

    private void deleteFiles(List<String> keys) {
        try {
            List<ObjectIdentifier> ids = keys.stream()
                    .map(key -> ObjectIdentifier.builder().key(key).build())
                    .toList();
            DeleteObjectsResponse response = s3Client.deleteObjects(requestBuilder -> requestBuilder
                    .bucket(bucketName)
                    .delete(delete -> delete.objects(ids)));
            if (response.hasErrors()) {
                log.error("Failed to delete image files of a deleted account: {}", response.errors());
            }
        } catch (RuntimeException ex) {
            log.error("Failed to delete image files of a deleted account: {}", keys, ex);
        }
    }
}
