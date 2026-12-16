package com.juny.coremall.auth;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.juny.coremall.auth.persistence.mapper")
@EnableDubbo
public class CoremallAuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoremallAuthApplication.class, args);
    }

}
