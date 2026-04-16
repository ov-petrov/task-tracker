FROM gradle:8.14.3-jdk21 AS build

WORKDIR /app

COPY build.gradle settings.gradle gradle.properties ./
COPY gradle ./gradle
COPY gradlew ./
COPY scripts/prepare-docker-runtime.sh ./scripts/prepare-docker-runtime.sh
COPY src ./src

RUN gradle clean bootJar --no-daemon
RUN sh scripts/prepare-docker-runtime.sh build/libs/demo-0.0.1-SNAPSHOT.jar build/runtime

FROM eclipse-temurin:21-jdk-alpine AS jre

# Avoid pushing the large stock JRE layer that GitVerse/Qrator rejects with HTTP 413.
RUN jlink \
    --add-modules java.base,java.logging,java.sql,java.naming,java.management,jdk.management,java.instrument,java.xml,java.desktop,java.net.http,java.security.sasl,jdk.unsupported,jdk.crypto.ec \
    --strip-debug \
    --no-man-pages \
    --no-header-files \
    --compress=2 \
    --output /jre

FROM alpine:3.23

ENV JAVA_HOME=/opt/jre
ENV PATH="${JAVA_HOME}/bin:${PATH}"

WORKDIR /app

COPY --from=jre /jre/ "${JAVA_HOME}/"
COPY --from=build /app/build/runtime/classes/ classes/
COPY --from=build /app/build/runtime/lib-0/ lib-0/
COPY --from=build /app/build/runtime/lib-1/ lib-1/
COPY --from=build /app/build/runtime/lib-2/ lib-2/
COPY --from=build /app/build/runtime/lib-3/ lib-3/

EXPOSE 8080

ENTRYPOINT ["java", "-cp", "/app/classes:/app/lib-0/*:/app/lib-1/*:/app/lib-2/*:/app/lib-3/*", "com.oleg.demo.DemoApplication"]
