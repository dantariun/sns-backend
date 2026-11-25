package com.showme.user.file.storage;

import java.io.IOException;
import java.io.InputStream;

public interface FileStorage {

    /** 저장 후 공개 URL 을 반환한다 */
    String store(String key, InputStream content, long size, String contentType) throws IOException;

    /** 이 저장소가 발급한 URL 인지 — 게시물에 외부 URL 을 끼워 넣지 못하게 막는 데 쓴다 */
    boolean isOwnedUrl(String url);
}
