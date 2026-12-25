package com.aiworldengine.modules.correction.domain;

import java.time.LocalDateTime;

public record SentenceCorrection(
        Long id,
        String originalText,
        String correctedText,
        String explanation,
        String source,
        LocalDateTime createdAt,
        boolean inReview
) {
}
