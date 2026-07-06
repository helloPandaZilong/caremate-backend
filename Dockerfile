# ── Stage 1: Build ────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# 의존성 캐시 레이어 분리 (pom.xml 변경 없으면 재빌드 스킵)
COPY pom.xml .
COPY mvnw .
COPY .mvn .mvn

RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# 소스 복사 후 빌드 (-DskipTests: Docker 빌드 시 테스트 제외)
COPY src ./src
RUN ./mvnw package -DskipTests -B

# ── Stage 2: Runtime ───────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

# 빌드 결과 JAR 복사
COPY --from=builder /app/target/caremate-backend-0.0.1-SNAPSHOT.jar app.jar

# 컨테이너 포트 노출
EXPOSE 8080

# 환경변수는 런타임에 주입 (K8s Secret / docker run -e)
ENTRYPOINT ["java", "-jar", "app.jar"]
