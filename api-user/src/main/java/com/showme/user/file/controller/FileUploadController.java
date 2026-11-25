package com.showme.user.file.controller;

import com.showme.core.common.ApiResponse;
import com.showme.user.file.dto.MediaKind;
import com.showme.user.file.dto.UploadResponse;
import com.showme.user.file.service.FileUploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "파일 업로드")
@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileUploadController {

    private final FileUploadService uploadService;

    @Operation(summary = "이미지 업로드", description = "jpg·png·gif·webp, 10MB 이하. 파일 시그니처 검사")
    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UploadResponse> image(@RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(uploadService.upload(file, MediaKind.IMAGE));
    }

    @Operation(summary = "비디오 업로드", description = "mp4·mov, 100MB 이하")
    @PostMapping(value = "/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UploadResponse> video(@RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(uploadService.upload(file, MediaKind.VIDEO));
    }

    @Operation(summary = "오디오 업로드", description = "mp3·m4a·aac·wav, 20MB 이하")
    @PostMapping(value = "/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UploadResponse> audio(@RequestPart("file") MultipartFile file) {
        return ApiResponse.ok(uploadService.upload(file, MediaKind.AUDIO));
    }
}
