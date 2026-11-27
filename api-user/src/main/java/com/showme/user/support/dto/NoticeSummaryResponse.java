package com.showme.user.support.dto;

import java.time.LocalDateTime;

public record NoticeSummaryResponse(Long id, String title, boolean read, LocalDateTime createdAt) {
}
