package com.showme.user.file.dto;

public record UploadResponse(String url, MediaKind kind, long size, String contentType) {
}
