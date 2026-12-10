package com.juny.coremall.bff.admin.controller;


import com.juny.coremall.bff.admin.dto.request.AdminCreateProductRequest;
import com.juny.coremall.bff.admin.dto.response.AdminProductDetailVO;
import com.juny.coremall.bff.admin.service.AdminProductService;
import com.juny.coremall.comm.api.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 *
 * Created by jun.Y on 2026/12/10
 */
@RestController
@RequestMapping("/api/v1/admin/products")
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

}
