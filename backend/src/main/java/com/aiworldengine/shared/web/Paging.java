package com.aiworldengine.shared.web;

import com.aiworldengine.shared.error.BusinessException;

/** One page of a list, counted from 1. */
public record Paging(int page, int size) {
    private static final int MAX_SIZE = 20;

    public Paging {
        if (page < 1) {
            throw new BusinessException("VALIDATION_ERROR", "页码必须为正整数");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new BusinessException("VALIDATION_ERROR", "每页条数应为 1 到 " + MAX_SIZE);
        }
    }

    public long offset() {
        return (page - 1L) * size;
    }
}
