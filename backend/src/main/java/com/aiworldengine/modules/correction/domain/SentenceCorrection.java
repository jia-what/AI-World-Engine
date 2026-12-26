package com.aiworldengine.modules.correction.domain;

import java.time.LocalDateTime;

/** @param errorType key of the {@link ErrorType}, or null when nothing was changed or the kind is unknown */
public record SentenceCorrection(
        Long id,
        String originalText,
        String correctedText,
        String explanation,
        String errorType,
        String source,
        LocalDateTime createdAt,
        boolean inReview
) {
}
