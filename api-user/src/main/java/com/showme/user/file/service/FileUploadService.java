package com.showme.user.file.service;

import com.showme.core.exception.BusinessException;
import com.showme.core.exception.ErrorCode;
import com.showme.user.file.dto.MediaKind;
import com.showme.user.file.dto.UploadResponse;
import com.showme.user.file.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileUploadService {

    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final FileStorage storage;

    public UploadResponse upload(MultipartFile file, MediaKind kind) {
        if (file == null || file.isEmpty()) throw new BusinessException(ErrorCode.FILE_EMPTY);
        if (file.getSize() > kind.maxBytes()) {
            throw new BusinessException(ErrorCode.FILE_SIZE_EXCEEDED,
                    "파일 크기는 " + kind.maxBytes() / 1024 / 1024 + "MB 이하여야 합니다.");
        }

        String ext = extensionOf(file.getOriginalFilename());
        if (!kind.allowsExtension(ext) || !kind.allowsContentType(file.getContentType())) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
        }
        if (kind == MediaKind.IMAGE && !hasImageSignature(file, ext)) {
            throw new BusinessException(ErrorCode.INVALID_FILE_TYPE);
        }

        // 원본 파일명은 저장 경로에 쓰지 않는다 (경로 조작·정보 노출 방지)
        String key = kind.folder() + "/" + LocalDate.now().format(DATE_PATH) + "/" + UUID.randomUUID() + "." + ext;
        try (InputStream in = file.getInputStream()) {
            String url = storage.store(key, in, file.getSize(), file.getContentType());
            return new UploadResponse(url, kind, file.getSize(), file.getContentType());
        } catch (IOException | RuntimeException e) {
            log.error("파일 업로드 실패 key={}", key, e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }

    private static String extensionOf(String filename) {
        String ext = StringUtils.getFilenameExtension(filename);
        return ext == null ? "" : ext.toLowerCase(Locale.ROOT);
    }

    /** 확장자·Content-Type 은 클라이언트가 바꿀 수 있으므로 이미지 파일 시그니처를 직접 확인한다 */
    private static boolean hasImageSignature(MultipartFile file, String ext) {
        byte[] head = new byte[12];
        try (InputStream in = file.getInputStream()) {
            int read = in.readNBytes(head, 0, head.length);
            if (read < 4) return false;
        } catch (IOException e) {
            return false;
        }
        return switch (ext) {
            case "jpg", "jpeg" -> startsWith(head, 0xFF, 0xD8, 0xFF);
            case "png" -> startsWith(head, 0x89, 0x50, 0x4E, 0x47);
            case "gif" -> startsWith(head, 0x47, 0x49, 0x46, 0x38);
            case "webp" -> startsWith(head, 0x52, 0x49, 0x46, 0x46)
                    && Arrays.equals(Arrays.copyOfRange(head, 8, 12), "WEBP".getBytes());
            default -> false;
        };
    }

    private static boolean startsWith(byte[] data, int... signature) {
        for (int i = 0; i < signature.length; i++) {
            if ((data[i] & 0xFF) != signature[i]) return false;
        }
        return true;
    }
}
