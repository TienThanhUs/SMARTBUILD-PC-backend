package com.smartbuildpc.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SmartBuildApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartBuildApplication.class, args);
    }
}
