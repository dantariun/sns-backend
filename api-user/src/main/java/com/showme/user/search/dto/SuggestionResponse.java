package com.showme.user.search.dto;

import java.util.List;

public record SuggestionResponse(List<UserResult> users, List<TagResult> tags) {
}
