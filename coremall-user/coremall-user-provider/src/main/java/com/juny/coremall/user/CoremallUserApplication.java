package com.juny.coremall.user;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.juny.coremall.user.infrastructure.persistence.mapper")
@EnableDubbo
public class CoremallUserApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoremallUserApplication.class, args);
    }

}
