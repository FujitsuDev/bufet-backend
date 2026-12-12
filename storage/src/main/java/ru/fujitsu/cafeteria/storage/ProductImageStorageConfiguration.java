package ru.fujitsu.cafeteria.storage;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URI;

@Configuration(proxyBeanMethods = false)
class ProductImageStorageConfiguration {
    @Bean
    ProductImageStorage productImageStorage(
            @Value("${cafeteria.storage.minio.endpoint:http://localhost:9000}") String endpoint,
            @Value("${cafeteria.storage.minio.public-url:http://localhost:9000}") URI publicUrl,
            @Value("${cafeteria.storage.minio.bucket:product-images}") String bucket,
            @Value("${cafeteria.storage.minio.access-key:}") String accessKey,
            @Value("${cafeteria.storage.minio.secret-key:}") String secretKey
    ) {
        var client = MinioClient.builder().endpoint(endpoint);
        if (!accessKey.isBlank() && !secretKey.isBlank()) {
            client.credentials(accessKey, secretKey);
        }
        MinioClient minio = client.build();
        minio.setTimeout(3_000, 10_000, 10_000);
        return new ProductImageStorage(minio, bucket, publicUrl);
    }
}
