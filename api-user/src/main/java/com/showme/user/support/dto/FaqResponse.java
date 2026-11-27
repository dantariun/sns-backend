package com.showme.user.support.dto;

import com.showme.core.entity.faq.Faq;
import com.showme.core.entity.faq.FaqCategory;

public record FaqResponse(Long id, FaqCategory category, String question, String answer) {

    public static FaqResponse from(Faq f) {
        return new FaqResponse(f.getId(), f.getCategory(), f.getQuestion(), f.getAnswer());
    }
}
