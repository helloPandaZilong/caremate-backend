# CareMate Backend

> ## 📌 이 저장소에 대하여
>
> 이 저장소는 **멋쟁이사자처럼(LikeLion) 팀 프로젝트**로 개발한 [likelion-caremate/caremate-backend](https://github.com/likelion-caremate/caremate-backend)의 전체 커밋 히스토리를 개인 포트폴리오용으로 이전(mirror)한 저장소입니다.
>
> **담당 파트**
> - **인증/인가(Auth) 전체** — JWT 발급/검증, Spring Security 설정, Redis 기반 Refresh Token 관리, Google OAuth2 소셜 로그인
> - **관리자(Admin) 도메인 전체** — 수리점 가입 승인/반려, 보험 약관 CRUD, 회원 차단/해제, LMS 관리, 수수료 청구, 통합 관제 대시보드
> - **감사/DLQ(Audit) 도메인** — 정산 엔진 실행 이력, 결제 무결성 검증, 로그인 접속 이력, DLQ 관리
> - **프로젝트 공통 기반 설계** — 글로벌 예외 처리, `ApiResponse` 공통 응답 규격, 페이징 응답 정의
> - 실제 기여 내역은 커밋 히스토리에서 확인 가능합니다.
>
> ---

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
