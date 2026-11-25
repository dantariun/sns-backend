package com.showme.user.file.dto;

import java.util.Set;

public enum MediaKind {
    IMAGE(10L * 1024 * 1024, Set.of("jpg", "jpeg", "png", "gif", "webp"), "image/"),
    VIDEO(100L * 1024 * 1024, Set.of("mp4", "mov"), "video/"),
    AUDIO(20L * 1024 * 1024, Set.of("mp3", "m4a", "aac", "wav"), "audio/");

    private final long maxBytes;
    private final Set<String> extensions;
    private final String contentTypePrefix;

    MediaKind(long maxBytes, Set<String> extensions, String contentTypePrefix) {
        this.maxBytes = maxBytes;
        this.extensions = extensions;
        this.contentTypePrefix = contentTypePrefix;
    }

    public long maxBytes() { return maxBytes; }
    public boolean allowsExtension(String ext) { return extensions.contains(ext); }
    public boolean allowsContentType(String type) { return type != null && type.startsWith(contentTypePrefix); }
    public String folder() { return name().toLowerCase(); }
}
