package com.kern.coremall.productservice;

import com.kern.coremall.common.core.exception.BizException;
import com.kern.coremall.common.core.exception.ErrorCode;
import com.kern.coremall.common.web.advice.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 轻量切片测试：直接用 standalone MockMvc 装配 GlobalExceptionHandler + 一个测试 Controller。
 * 不加载任何 Spring 应用上下文（无 DataSource / Mapper / 组件扫描），本地无 MySQL 也可运行。
 * Created by kern on 2026/11/16
 */
class GlobalExceptionHandlerIntegrationTests {

    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new TestController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void bizExceptionIsHandledByGlobalAdvice() throws Exception {
        mockMvc.perform(get("/test/boom"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCode.NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.message").value(ErrorCode.NOT_FOUND.getMessage()));
    }

    @RestController
    static class TestController {

        @GetMapping("/test/boom")
        String boom() {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
    }
}