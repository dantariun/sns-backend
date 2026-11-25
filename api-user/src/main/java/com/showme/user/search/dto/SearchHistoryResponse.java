package com.showme.user.search.dto;

import java.time.LocalDateTime;

public record SearchHistoryResponse(Long id, String keyword, LocalDateTime searchedAt) {
}
