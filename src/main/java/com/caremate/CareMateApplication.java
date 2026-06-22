package com.caremate;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableAsync
@EnableScheduling // NoShowScheduler(주문 워크플로우 노쇼 자동 판정) 동작을 위해 필요
@SpringBootApplication
@MapperScan("com.caremate.dashboard.mapper") // MyBatis @Mapper 인터페이스 명시적 등록(자동설정 미동작 대비)
public class CareMateApplication {

    public static void main(String[] args) {
        SpringApplication.run(CareMateApplication.class, args);
    }
}
