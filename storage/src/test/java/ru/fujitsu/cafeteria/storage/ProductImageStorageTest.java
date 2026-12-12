package ru.fujitsu.cafeteria.storage;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static ru.fujitsu.cafeteria.storage.ProductImageException.Reason.*;

class ProductImageStorageTest {
    private MinioClient minio;
    private ProductImageStorage storage;

    @BeforeEach
    void setUp() {
        minio = mock(MinioClient.class);
        storage = new ProductImageStorage(minio, "product-images", URI.create("http://images.example.test:9000/"));
    }

    @ParameterizedTest
    @CsvSource({"png,png,image/png", "jpeg,jpg,image/jpeg", "webp,webp,image/webp"})
    void usesImageContentToSetKeyAndContentType(String format, String extension, String contentType) throws Exception {
        var image = storage.upload(file(imageBytes(format)));
        var second = storage.upload(file(imageBytes(format)));

        assertThat(image.key()).matches("products/[0-9a-f-]{36}\\." + extension).isNotEqualTo(second.key());
        assertThat(image.url()).isEqualTo("http://images.example.test:9000/product-images/" + image.key());
        var args = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minio, times(2)).putObject(args.capture());
        assertThat(args.getAllValues().getFirst().object()).isEqualTo(image.key());
        assertThat(args.getAllValues().getFirst().bucket()).isEqualTo("product-images");
        assertThat(args.getAllValues().getFirst().contentType()).isEqualTo(contentType);
    }

    @Test
    void rejectsUnsupportedEmptyOversizedAndTruncatedFilesBeforeUpload() throws IOException {
        byte[] png = imageBytes("png");
        assertReason(new byte[]{1, 2, 3}, UNSUPPORTED_IMAGE_FORMAT);
        assertReason(new byte[0], INVALID_IMAGE);
        assertReason(new byte[5 * 1024 * 1024 + 1], IMAGE_TOO_LARGE);
        assertReason(Arrays.copyOf(png, png.length - 1), INVALID_IMAGE);
        verifyNoInteractions(minio);
    }

    @Test
    void reportsMinioFailure() throws Exception {
        when(minio.putObject(any())).thenThrow(new IOException("Offline"));
        assertReason(imageBytes("png"), STORAGE_UNAVAILABLE);
    }

    @Test
    void deletesByObjectKey() throws Exception {
        var image = storage.upload(file(imageBytes("png")));
        storage.delete(image);

        var args = ArgumentCaptor.forClass(RemoveObjectArgs.class);
        verify(minio).removeObject(args.capture());
        assertThat(args.getValue().bucket()).isEqualTo("product-images");
        assertThat(args.getValue().object()).isEqualTo(image.key());
    }

    @Test
    void rejectsPublicUrlThatCannotFitProductField() {
        URI publicUrl = URI.create("https://images.example.test/" + "a".repeat(220));
        assertThatThrownBy(() -> new ProductImageStorage(minio, "product-images", publicUrl))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private void assertReason(byte[] bytes, ProductImageException.Reason reason) {
        assertThatThrownBy(() -> storage.upload(file(bytes)))
                .isInstanceOfSatisfying(ProductImageException.class, error -> assertThat(error.reason()).isEqualTo(reason));
    }

    private MockMultipartFile file(byte[] bytes) {
        return new MockMultipartFile("image", "misleading.txt", "text/plain", bytes);
    }

    private byte[] imageBytes(String format) throws IOException {
        if ("webp".equals(format)) {
            return Base64.getDecoder().decode("UklGRiIAAABXRUJQVlA4IBYAAAAwAQCdASoBAAEADsD+JaQAA3AAAAAA");
        }
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), format, bytes);
        return bytes.toByteArray();
    }
}
