# CareMate Backend

스마트폰 A/S 보험 통합 관리 플랫폼

## 기술 스택

- Java 21
- Spring Boot 3.3
- Spring Security + JWT
- JPA + MyBatis
- MySQL / MongoDB / Redis
- Spring Batch
- AWS S3
- Jenkins / Docker

## 패키지 구조

```
com.caremate
├── global
├── auth
├── member
├── admin
├── shop
├── insurance
├── order
├── repair
├── payment
├── settlement
├── claim
├── batch
├── monitoring
├── notification
├── dashboard
├── lms
└── audit
```

## 로컬 실행

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

## 브랜치 전략

```
main      # 프로덕션
develop   # 통합 개발
feature/* # 기능 개발
```
