package com.showme.user.notification.dto;

import com.showme.core.entity.notification.NotificationSetting;

public record NotificationSettingResponse(
        boolean followPush, boolean likePush, boolean commentPush, boolean chatPush, boolean noticePush) {

    public static NotificationSettingResponse from(NotificationSetting s) {
        return new NotificationSettingResponse(s.isFollowPush(), s.isLikePush(), s.isCommentPush(),
                s.isChatPush(), s.isNoticePush());
    }
}
