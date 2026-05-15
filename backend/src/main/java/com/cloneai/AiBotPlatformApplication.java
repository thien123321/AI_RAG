package com.cloneai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
public class AiBotPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiBotPlatformApplication.class, args);
    }
}

