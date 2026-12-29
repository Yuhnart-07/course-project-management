FROM node:24.21.0-bookworm-slim AS css
WORKDIR /workspace

COPY package.json package-lock.json ./
RUN npm ci

COPY src/main/frontend ./src/main/frontend
COPY src/main/resources/templates ./src/main/resources/templates
COPY src/main/resources/static/js ./src/main/resources/static/js
COPY src/dev/resources/templates ./src/dev/resources/templates

RUN npm run build:css

FROM eclipse-temurin:17.0.21.1_2-jdk-jammy AS build
ARG BUILD_MODE=prod
WORKDIR /workspace

RUN test "$BUILD_MODE" = "prod" || test "$BUILD_MODE" = "demo" || (echo "Invalid BUILD_MODE=$BUILD_MODE (expected prod or demo)" >&2 && exit 1)

COPY .mvn ./.mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw

COPY src/main ./src/main
COPY src/dev/java/vn/edu/ptit/courseproject/support/seed ./src/dev/java/vn/edu/ptit/courseproject/support/seed
COPY src/dev/resources/db/seed ./src/dev/resources/db/seed
COPY src/dev/mode/demo ./src/dev/mode/demo
COPY --from=css /workspace/target/generated-resources/static/css/app.css ./target/generated-resources/static/css/app.css

RUN if [ "$BUILD_MODE" = "demo" ]; then \
        ./mvnw -B -ntp -Pdemo -Dmaven.test.skip=true package && \
        cp target/demo/course-project-management-0.0.1-SNAPSHOT.jar /workspace/app.jar; \
    else \
        rm -rf src/dev && \
        ./mvnw -B -ntp -Dmaven.test.skip=true package && \
        cp target/course-project-management-0.0.1-SNAPSHOT.jar /workspace/app.jar; \
    fi

FROM eclipse-temurin:17.0.21.1_2-jre-jammy AS runtime
RUN groupadd -r app && useradd -r -g app -d /app -s /usr/sbin/nologin app

WORKDIR /app
RUN mkdir -p /var/lib/course-project/storage/temporary /var/lib/course-project/storage/submissions && \
    chown -R app:app /var/lib/course-project/storage

COPY --from=build --chown=app:app /workspace/app.jar /app/app.jar

ENV TZ=Asia/Ho_Chi_Minh
EXPOSE 8080
USER app

HEALTHCHECK --interval=10s --timeout=3s --start-period=25s --retries=6 \
    CMD curl -fsS http://127.0.0.1:8080/css/app.css > /dev/null || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
