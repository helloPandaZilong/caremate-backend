package com.caremate;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 4번 담당 모듈 단독 실행용 엔트리포인트.
 * com.caremate 루트에 위치해야 shop/order/dashboard/global 전 패키지가 컴포넌트 스캔된다.
 * 실제 통합 시에는 1번이 구축하는 루트 애플리케이션과 합쳐지며 이 클래스는 제거된다.
 *
 * MyBatis 매퍼 자동 스캔이 동작하지 않을 경우를 대비해 @MapperScan으로
 * 매퍼 패키지를 명시적으로 등록한다 (ShopDashboardMapper 등).
 */
@SpringBootApplication
@EnableScheduling // NoShowScheduler 동작을 위해 필요
@MapperScan("com.caremate.dashboard.mapper")
public class CaremateShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(CaremateShopApplication.class, args);
    }
}
