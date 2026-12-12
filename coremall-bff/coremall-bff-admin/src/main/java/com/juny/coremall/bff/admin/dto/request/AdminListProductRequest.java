package com.juny.coremall.bff.admin.dto.request;


import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 *
 * Created by jun.Y on 2026/12/12
 */
public record AdminListProductRequest(
        @Positive Long categoryId,

        @Size(max = 16) String status,

        @Size(max = 64) String keyword,

        @Min(1) Integer pageNum,
        @Min(1) @Max(100) Integer pageSize
) {
    public AdminListProductRequest {
        if (pageNum == null) pageNum = 1;
        if (pageSize == null) pageSize = 20;
    }
}
