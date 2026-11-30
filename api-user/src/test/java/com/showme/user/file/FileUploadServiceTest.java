package com.showme.user.file;

import com.showme.core.exception.ErrorCode;
import com.showme.user.file.dto.MediaKind;
import com.showme.user.file.dto.UploadResponse;
import com.showme.user.file.service.FileUploadService;
import com.showme.user.file.storage.FileStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.io.InputStream;

import static com.showme.user.support.Fixtures.assertError;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class FileUploadServiceTest {

    static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    @Mock FileStorage storage;
    @InjectMocks FileUploadService service;

    @Test
    void 정상_이미지는_원본_파일명_없이_UUID_경로로_저장한다() throws IOException {
        given(storage.store(anyString(), any(InputStream.class), anyLong(), anyString()))
                .willAnswer(inv -> "/uploads/" + inv.getArgument(0));

        UploadResponse res = service.upload(new MockMultipartFile("file", "내사진.PNG", "image/png", PNG), MediaKind.IMAGE);

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(storage).store(key.capture(), any(), anyLong(), eq("image/png"));
        assertThat(key.getValue()).matches("image/\\d{4}/\\d{2}/\\d{2}/[0-9a-f-]{36}\\.png").doesNotContain("내사진");
        assertThat(res.url()).isEqualTo("/uploads/" + key.getValue());
    }

    @Test
    void 확장자만_png인_텍스트_파일은_거부한다() {
        assertError(() -> service.upload(
                new MockMultipartFile("file", "evil.png", "image/png", "<script>".getBytes()), MediaKind.IMAGE),
                ErrorCode.INVALID_FILE_TYPE);
        verifyNoInteractions(storage);
    }

    @Test
    void 허용하지_않는_확장자와_콘텐츠_타입은_거부한다() {
        assertError(() -> service.upload(new MockMultipartFile("file", "a.svg", "image/svg+xml", "<svg/>".getBytes()),
                MediaKind.IMAGE), ErrorCode.INVALID_FILE_TYPE);
        assertError(() -> service.upload(new MockMultipartFile("file", "a.png", "video/mp4", PNG),
                MediaKind.IMAGE), ErrorCode.INVALID_FILE_TYPE);
    }

    @Test
    void 빈_파일과_용량_초과_파일은_거부한다() {
        assertError(() -> service.upload(new MockMultipartFile("file", "a.png", "image/png", new byte[0]),
                MediaKind.IMAGE), ErrorCode.FILE_EMPTY);
        assertError(() -> service.upload(new MockMultipartFile("file", "a.m4a", "audio/mp4", new byte[21 * 1024 * 1024]),
                MediaKind.AUDIO), ErrorCode.FILE_SIZE_EXCEEDED);
    }

    @Test
    void 저장소_오류는_업로드_실패로_감싼다() throws IOException {
        given(storage.store(anyString(), any(), anyLong(), anyString())).willThrow(new IOException("disk full"));

        assertError(() -> service.upload(new MockMultipartFile("file", "a.png", "image/png", PNG), MediaKind.IMAGE),
                ErrorCode.FILE_UPLOAD_FAILED);
    }
}
