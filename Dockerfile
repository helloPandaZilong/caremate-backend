# Jenkins가 Maven 빌드한 JAR을 그대로 이미지로 패키징
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Jenkins stage('Maven Build')에서 생성된 JAR 복사
COPY target/caremate-backend-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

# 환경변수는 런타임에 주입 (K8s Secret / docker run -e)
ENTRYPOINT ["java", "-jar", "app.jar"]
