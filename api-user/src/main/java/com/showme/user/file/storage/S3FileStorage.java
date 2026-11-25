package com.showme.user.file.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.InputStream;

@Component
@ConditionalOnProperty(name = "storage.type", havingValue = "s3")
public class S3FileStorage implements FileStorage {

    private final S3Client s3Client;
    private final String bucket;
    private final String baseUrl;

    public S3FileStorage(S3Client s3Client,
                         @Value("${storage.s3.bucket}") String bucket,
                         @Value("${storage.s3.base-url}") String baseUrl) {
        this.s3Client = s3Client;
        this.bucket = bucket;
        this.baseUrl = baseUrl;
    }

    @Override
    public String store(String key, InputStream content, long size, String contentType) {
        s3Client.putObject(PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(key)
                        .contentType(contentType)
                        .build(),
                RequestBody.fromInputStream(content, size));
        return baseUrl + "/" + key;
    }

    @Override
    public boolean isOwnedUrl(String url) {
        return url != null && url.startsWith(baseUrl + "/");
    }
}
