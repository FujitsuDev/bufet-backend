package ru.fujitsu.cafeteria.storage;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.util.UUID;

import static ru.fujitsu.cafeteria.storage.ProductImageException.Reason.STORAGE_UNAVAILABLE;

public class ProductImageStorage {
    private static final Logger log = LoggerFactory.getLogger(ProductImageStorage.class);
    private static final String PRODUCT_PREFIX = "products/";
    private static final int MAX_PICTURE_URL_LENGTH = 255;

    private final MinioClient minio;
    private final String bucket;
    private final String publicBucketUrl;

    ProductImageStorage(MinioClient minio, String bucket, URI publicUrl) {
        if (!("http".equals(publicUrl.getScheme()) || "https".equals(publicUrl.getScheme()))
                || publicUrl.getHost() == null || publicUrl.getUserInfo() != null
                || publicUrl.getQuery() != null || publicUrl.getFragment() != null) {
            throw new IllegalArgumentException("MinIO public URL must be an HTTP(S) base URL");
        }
        this.minio = minio;
        this.bucket = bucket;
        this.publicBucketUrl = publicUrl.toASCIIString().replaceFirst("/+$", "") + "/" + bucket + "/";
        // The longest object key consists of the prefix, a UUID and a .webp extension.
        if (publicBucketUrl.length() + PRODUCT_PREFIX.length() + 36 + ".webp".length() > MAX_PICTURE_URL_LENGTH) {
            throw new IllegalArgumentException("MinIO public URL is too long for product picture URLs");
        }
    }

    public StoredImage upload(MultipartFile file) {
        ProductImage image = ProductImage.read(file);
        String key = PRODUCT_PREFIX + UUID.randomUUID() + "." + image.format().extension;
        PutObjectArgs args = PutObjectArgs.builder()
                .bucket(bucket)
                .object(key)
                .stream(new ByteArrayInputStream(image.bytes()), image.bytes().length, -1)
                .contentType(image.format().contentType)
                .build();
        try {
            minio.putObject(args);
        } catch (Exception e) {
            log.warn("Could not upload product image to MinIO", e);
            throw unavailable(e);
        }
        return new StoredImage(key, publicBucketUrl + key);
    }

    public void delete(StoredImage image) {
        try {
            minio.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(image.key()).build());
        } catch (Exception e) {
            throw unavailable(e);
        }
    }

    private ProductImageException unavailable(Exception cause) {
        return new ProductImageException(STORAGE_UNAVAILABLE, "Image storage is temporarily unavailable", cause);
    }

    public record StoredImage(String key, String url) {}
}
