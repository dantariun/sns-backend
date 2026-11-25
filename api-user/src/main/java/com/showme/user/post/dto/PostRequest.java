package com.showme.user.post.dto;

import com.showme.core.entity.post.PostVisibility;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 본문의 #해시태그는 자동으로 tags 에 합쳐진다. 본문·미디어 중 하나는 있어야 한다 */
public record PostRequest(
        @Size(max = 2000, message = "본문은 2,000자 이하여야 합니다.") String content,
        PostVisibility visibility,
        @Size(max = 10, message = "미디어는 10개까지 첨부할 수 있습니다.") List<String> mediaUrls,
        @Size(max = 10, message = "태그는 10개까지 입력할 수 있습니다.") List<String> tags
) {
    public List<String> mediaUrlsOrEmpty() { return mediaUrls != null ? mediaUrls : List.of(); }
    public List<String> tagsOrEmpty() { return tags != null ? tags : List.of(); }
}
