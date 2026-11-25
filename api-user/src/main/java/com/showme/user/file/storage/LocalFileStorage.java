package com.showme.user.file.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** 로컬 개발용 — 디스크에 저장하고 /uploads/** 로 서빙한다 (LocalUploadResourceConfig) */
@Component
@ConditionalOnProperty(name = "storage.type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorage implements FileStorage {

    private final Path root;
    private final String baseUrl;

    public LocalFileStorage(@Value("${storage.local.dir}") String dir,
                            @Value("${storage.local.base-url}") String baseUrl) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.baseUrl = baseUrl;
    }

    @Override
    public String store(String key, InputStream content, long size, String contentType) throws IOException {
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IOException("저장 경로가 올바르지 않습니다.");
        Files.createDirectories(target.getParent());
        Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        return baseUrl + "/" + key;
    }

    @Override
    public boolean isOwnedUrl(String url) {
        return url != null && url.startsWith(baseUrl + "/") && !url.contains("..");
    }

    public Path getRoot() {
        return root;
    }
}
