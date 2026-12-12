package com.juny.coremall.bff.admin.controller;


import com.juny.coremall.bff.admin.dto.request.AdminCreateProductRequest;
import com.juny.coremall.bff.admin.dto.request.AdminDeleteProductRequest;
import com.juny.coremall.bff.admin.dto.request.AdminListProductRequest;
import com.juny.coremall.bff.admin.dto.request.AdminUpdateProductRequest;
import com.juny.coremall.bff.admin.dto.response.AdminProductDetailVO;
import com.juny.coremall.bff.admin.dto.response.AdminProductPageVO;
import com.juny.coremall.bff.admin.service.AdminProductService;
import com.juny.coremall.comm.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@RestController
@RequestMapping("/api/admin/product")
@RequiredArgsConstructor
@Validated
@Slf4j
public class AdminProductController {

    private final AdminProductService adminProductService;

    @PostMapping("/create")
    public ApiResponse<AdminProductDetailVO> create(
            @Valid @RequestBody AdminCreateProductRequest request) {
        return ApiResponse.ok(adminProductService.create(request));
    }

    @PostMapping("/update")
    public ApiResponse<AdminProductDetailVO> update(@Valid @RequestBody AdminUpdateProductRequest request) {
        return ApiResponse.ok(adminProductService.update(request));
    }

    @PostMapping("/delete")
    public ApiResponse<Void> delete(@Valid @RequestBody AdminDeleteProductRequest request) {
        adminProductService.delete(request);
        return ApiResponse.ok(null);
    }

    @GetMapping("/detail")
    public ApiResponse<AdminProductDetailVO> detail(@RequestParam @NotNull @Positive Long productId) {
        return ApiResponse.ok(adminProductService.detail(productId));
    }

    @GetMapping("/page")
    public ApiResponse<AdminProductPageVO> page(@Valid AdminListProductRequest request) {
        return ApiResponse.ok(adminProductService.page(request));
    }
}
