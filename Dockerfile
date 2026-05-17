# Build stage
FROM gradle:8.12-jdk21-alpine AS build
WORKDIR /app
COPY --chown=gradle:gradle build.gradle.kts settings.gradle.kts gradle.properties* ./
COPY --chown=gradle:gradle gradle ./gradle
RUN gradle --no-daemon dependencies --stacktrace || true
COPY --chown=gradle:gradle src ./src
RUN gradle --no-daemon bootJar -x test --stacktrace

# Runtime stage
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Create non-root user for security
RUN addgroup -S karate && adduser -S karate -G karate

# Install curl for health checks
RUN apk add --no-cache curl

# Create directories
RUN mkdir -p /app/logs && chown -R karate:karate /app

USER karate:karate

# Copy the built JAR
COPY --from=build /app/build/libs/*.jar app.jar

# Coolify compatible - uses PORT environment variable
ENV PORT=8080
EXPOSE ${PORT}

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:${PORT}/actuator/health || exit 1

# JVM options optimized for containers
ENTRYPOINT ["sh", "-c", "java -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/app/logs -Dserver.port=${PORT} -jar app.jar"]
