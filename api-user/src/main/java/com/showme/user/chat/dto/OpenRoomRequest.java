package com.showme.user.chat.dto;

import jakarta.validation.constraints.NotNull;

public record OpenRoomRequest(@NotNull(message = "대화 상대를 지정해주세요.") Long targetId) {
}
