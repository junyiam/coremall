package com.kern.coremall.product;

import com.kern.coremall.common.web.advice.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 验证 common-web 中的 GlobalExceptionHandler 已被组件扫描注册为 Spring Bean
 * （依赖 scanBasePackages = "com.kern.coremall"，否则 @RestControllerAdvice 不会被扫到）。
 * Created by kern on 2026/11/16
 */
@SpringBootTest
class GlobalExceptionHandlerIntegrationTests {

    @Autowired
    ApplicationContext applicationContext;

    @Test
    void globalExceptionHandlerIsRegistered() {
        GlobalExceptionHandler handler = applicationContext.getBean(GlobalExceptionHandler.class);
        assertNotNull(handler);
    }
}