# =========================
# Build stage
# =========================
FROM gradle:9.0.0-jdk21 AS build

LABEL maintainer="kousik"

WORKDIR /home/gradle/src

# Copy Gradle files first (better layer caching)
COPY --chown=gradle:gradle build.gradle settings.gradle gradlew gradle/ ./
RUN gradle dependencies --no-daemon || true

# Copy application source
COPY --chown=gradle:gradle . .

# Build JAR
ENV GRADLE_OPTS="-Xmx2g -Dorg.gradle.daemon=false"
RUN gradle build --no-daemon -x test


# =========================
# Runtime stage
# =========================
FROM eclipse-temurin:21-jre-jammy

# Install netcat only if required (health checks, etc.)
RUN apt-get update && apt-get install -y --no-install-recommends netcat \
    && rm -rf /var/lib/apt/lists/*

# Create non-root user
RUN useradd -ms /bin/bash easynoks

WORKDIR /home/easynoks

# Copy built JAR
COPY --from=build /home/gradle/src/build/libs/user-0.0.1-SNAPSHOT.jar app.jar

# Switch to non-root user
USER easynoks

# JVM tuned for Spring Boot containers
ENV JAVA_OPTS="-Xms250m -Xmx350m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -XX:+ExitOnOutOfMemoryError"

CMD ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]