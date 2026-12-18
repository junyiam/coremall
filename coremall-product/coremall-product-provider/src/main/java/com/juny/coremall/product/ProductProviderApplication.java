package com.juny.coremall.product;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@SpringBootApplication(scanBasePackages = "com.juny.coremall.product")
@MapperScan("com.juny.coremall.product.infrastructure.persistence.mapper")
@EnableDubbo
@EnableScheduling
@EnableTransactionManagement
public class ProductProviderApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProductProviderApplication.class);
    }
}
