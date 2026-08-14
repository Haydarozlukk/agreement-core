# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /build
COPY pom.xml ./
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package \
    && mv target/agreement-core-*.jar target/app.jar

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S agreement-core && adduser -S agreement-core -G agreement-core
WORKDIR /app
COPY --from=build /build/target/app.jar app.jar
USER agreement-core
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
