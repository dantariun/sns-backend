# syntax=docker/dockerfile:1
# 모듈 하나를 이미지로 만든다:  docker build --build-arg MODULE=api-user -t sns-backend-api-user .

FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
COPY core core
COPY api-admin api-admin
COPY api-user api-user
ARG MODULE
RUN --mount=type=cache,target=/root/.gradle ./gradlew :${MODULE}:bootJar -x test --no-daemon -q

FROM eclipse-temurin:21-jre-alpine
ARG MODULE
RUN addgroup -S app && adduser -S -u 1001 -G app app
WORKDIR /app
COPY --from=build /workspace/${MODULE}/build/libs/app.jar app.jar
USER app
EXPOSE 8080 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
