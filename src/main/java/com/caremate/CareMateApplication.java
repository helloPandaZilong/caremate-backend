package com.caremate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
public class CareMateApplication {

    public static void main(String[] args) {
        SpringApplication.run(CareMateApplication.class, args);
    }
}
