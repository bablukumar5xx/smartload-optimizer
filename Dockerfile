FROM gradle:8-jdk21-alpine AS build
WORKDIR /app

COPY build.gradle settings.gradle ./
COPY src src

RUN gradle clean bootJar -x test --no-daemon
RUN java -Djarmode=layertools -jar build/libs/*.jar extract --destination build/extracted

FROM eclipse-temurin:21-jdk-alpine
VOLUME /tmp
WORKDIR /app
ARG EXTRACTED=/app/build/extracted
COPY --from=build ${EXTRACTED}/dependencies/ ./
COPY --from=build ${EXTRACTED}/spring-boot-loader/ ./
COPY --from=build ${EXTRACTED}/snapshot-dependencies/ ./
COPY --from=build ${EXTRACTED}/application/ ./
ENTRYPOINT ["java","org.springframework.boot.loader.launch.JarLauncher"]
