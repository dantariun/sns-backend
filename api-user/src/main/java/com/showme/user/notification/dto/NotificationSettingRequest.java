package com.showme.user.notification.dto;

import jakarta.validation.constraints.NotNull;

public record NotificationSettingRequest(
        @NotNull(message = "followPush 값이 필요합니다.") Boolean followPush,
        @NotNull(message = "likePush 값이 필요합니다.") Boolean likePush,
        @NotNull(message = "commentPush 값이 필요합니다.") Boolean commentPush,
        @NotNull(message = "chatPush 값이 필요합니다.") Boolean chatPush,
        @NotNull(message = "noticePush 값이 필요합니다.") Boolean noticePush
) {
}
