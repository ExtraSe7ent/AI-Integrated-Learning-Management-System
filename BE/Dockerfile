# Backend Spring Boot (Java 17+). Build context: thư mục BE.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN chmod +x mvnw && ./mvnw -B -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 lms && mkdir -p /app/data && chown lms /app/data
COPY --from=build /app/target/lms-backend-1.0.0.jar app.jar
# Gói miễn phí chỉ có ~512 MB RAM: giới hạn heap, dùng GC nhẹ.
ENV SPRING_PROFILES_ACTIVE=prod \
    LMS_STORAGE_ROOT=/app/data \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+UseSerialGC -Xss512k"
USER lms
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
