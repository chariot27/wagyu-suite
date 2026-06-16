package com.wagyu.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.wagyu")
public class WagyuApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(WagyuApiApplication.class, args);
    }
}
