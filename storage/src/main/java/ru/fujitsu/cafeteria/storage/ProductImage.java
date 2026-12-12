package ru.fujitsu.cafeteria.storage;

import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.Iterator;
import java.util.concurrent.atomic.AtomicBoolean;

import static ru.fujitsu.cafeteria.storage.ProductImageException.Reason.*;

record ProductImage(byte[] bytes, Format format) {
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final long MAX_PIXELS = 25_000_000;

    enum Format {
        JPEG("jpg", "image/jpeg"),
        PNG("png", "image/png"),
        WEBP("webp", "image/webp");

        final String extension;
        final String contentType;

        Format(String extension, String contentType) {
            this.extension = extension;
            this.contentType = contentType;
        }
    }

    static ProductImage read(MultipartFile file) {
        if (file.getSize() > MAX_BYTES) {
            throw tooLarge();
        }
        byte[] bytes;
        try (InputStream stream = file.getInputStream()) {
            bytes = stream.readNBytes(MAX_BYTES + 1);
        } catch (IOException e) {
            throw invalid(e);
        }
        if (bytes.length > MAX_BYTES) {
            throw tooLarge();
        }
        if (bytes.length == 0) {
            throw invalid(null);
        }

        Format format = detect(bytes);
        if (!hasCompleteContainer(bytes, format)) {
            throw invalid(null);
        }
        decode(bytes, format);
        return new ProductImage(bytes, format);
    }

    private static Format detect(byte[] bytes) {
        if (matches(bytes, 0, (byte) 0xff, (byte) 0xd8)) {
            return Format.JPEG;
        }
        if (matches(bytes, 0, (byte) 0x89, (byte) 'P', (byte) 'N', (byte) 'G')) {
            return Format.PNG;
        }
        if (matches(bytes, 0, (byte) 'R', (byte) 'I', (byte) 'F', (byte) 'F')
                && matches(bytes, 8, (byte) 'W', (byte) 'E', (byte) 'B', (byte) 'P')) {
            return Format.WEBP;
        }
        throw new ProductImageException(UNSUPPORTED_IMAGE_FORMAT, "Supported image formats are JPEG, PNG and WebP", null);
    }

    private static boolean hasCompleteContainer(byte[] bytes, Format format) {
        return switch (format) {
            case JPEG -> matches(bytes, bytes.length - 2, (byte) 0xff, (byte) 0xd9);
            case PNG -> matches(bytes, bytes.length - 12, (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                    (byte) 'I', (byte) 'E', (byte) 'N', (byte) 'D', (byte) 0xae, (byte) 0x42, (byte) 0x60, (byte) 0x82);
            case WEBP -> Integer.toUnsignedLong(ByteBuffer.wrap(bytes, 4, 4)
                    .order(ByteOrder.LITTLE_ENDIAN).getInt()) == bytes.length - 8L;
        };
    }

    private static boolean matches(byte[] bytes, int offset, byte... signature) {
        return offset >= 0 && bytes.length - offset >= signature.length
                && Arrays.equals(bytes, offset, offset + signature.length, signature, 0, signature.length);
    }

    private static void decode(byte[] bytes, Format format) {
        Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName(format.name());
        if (!readers.hasNext()) {
            throw new IllegalStateException("ImageIO reader is missing for " + format);
        }

        ImageReader reader = readers.next();
        AtomicBoolean warning = new AtomicBoolean();
        reader.addIIOReadWarningListener((source, message) -> warning.set(true));
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            reader.setInput(input, false, true);
            long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
            if (pixels <= 0 || pixels > MAX_PIXELS) {
                throw new ProductImageException(INVALID_IMAGE, "Image size must be at most 25 megapixels", null);
            }
            if (reader.read(0) == null || warning.get()) {
                throw invalid(null);
            }
        } catch (ProductImageException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw invalid(e);
        } finally {
            reader.dispose();
        }
    }

    private static ProductImageException invalid(Throwable cause) {
        return new ProductImageException(INVALID_IMAGE, "Image is empty or damaged", cause);
    }

    static ProductImageException tooLarge() {
        return new ProductImageException(IMAGE_TOO_LARGE, "Image must be at most 5 MiB", null);
    }
}
