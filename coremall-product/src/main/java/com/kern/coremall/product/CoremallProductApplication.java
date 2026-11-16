package com.kern.coremall.product;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.kern.coremall.product")
public class CoremallProductApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoremallProductApplication.class, args);
    }

}
