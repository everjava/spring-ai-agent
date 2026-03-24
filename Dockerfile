# ╔══════════════════════════════════════════════════════════════════════╗
# ║               MULTI-STAGE DOCKERFILE — Spring AI Agent             ║
# ╚══════════════════════════════════════════════════════════════════════╝
#
# Two stages:
#   1. builder  — full JDK + Maven, compiles the fat JAR
#   2. runtime  — slim JRE only, runs the JAR
#
# Multi-stage keeps the final image small (~280 MB vs ~600 MB single-stage)
# because Maven, the JDK compiler, and source code are left behind in stage 1.
#
# Build manually (optional — docker compose build does this automatically):
#   docker build -t spring-ai-agent .
#
# Run standalone (still needs Ollama running separately):
#   docker run -p 8080:8080 \
#     -e OLLAMA_BASE_URL=http://host.docker.internal:11434 \
#     spring-ai-agent

# ─── STAGE 1: BUILD ──────────────────────────────────────────────────────
# Eclipse Temurin is the recommended OpenJDK distribution.
# Java 21 is used here because Java 25 Docker images are not yet on Docker Hub
# as of the project creation date. The compiled bytecode is compatible — you
# can switch to eclipse-temurin:25-jdk-alpine once it's available.
#FROM eclipse-temurin:21-jdk-alpine AS builder
FROM maven:3.9-eclipse-temurin-25-alpine AS builder
# Set a working directory inside the container for the build
WORKDIR /build

# ── Dependency layer cache trick ──────────────────────────────────────────
# Copy ONLY pom.xml first and download dependencies before copying source.
# Docker caches this layer separately — if your pom.xml doesn't change,
# Maven won't re-download the internet on every code change.
COPY pom.xml .

# Download all dependencies declared in pom.xml into the local Maven cache.
# -q = quiet, -B = batch mode (no interactive prompts)
# The "go-offline" goal resolves everything transitively.
RUN mvn -q -B dependency:go-offline

# ── Source copy ───────────────────────────────────────────────────────────
# Copy the rest of the project now that dependencies are cached
COPY src ./src

# ── Compile and package ───────────────────────────────────────────────────
# -DskipTests: skip running tests during image build (run them in CI instead)
# The result is a fat JAR at target/spring-ai-agent-1.0.0.jar
RUN mvn -q -B package -DskipTests

# ─── STAGE 2: RUNTIME ────────────────────────────────────────────────────
# Use a minimal JRE image (not JDK) — no compiler, no javac, smaller attack surface.
# alpine variant is ~50% smaller than the debian-slim variant.
FROM eclipse-temurin:25-jre-alpine AS runtime

# Install curl — needed by the Docker healthcheck command
# (curl is not included in the alpine JRE base image)
RUN apk add --no-cache curl

# Create a non-root user to run the application.
# Running as root inside a container is a security anti-pattern.
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Set the working directory for the application
WORKDIR /app

# Copy only the fat JAR from the builder stage — nothing else
COPY --from=builder /build/target/spring-ai-agent-*.jar app.jar

# Transfer ownership of the JAR to the non-root user
RUN chown appuser:appgroup app.jar

# Switch to non-root user for all subsequent commands and at runtime
USER appuser

# Expose the application port (must match server.port in application.properties)
EXPOSE 8080

# ── JVM tuning ────────────────────────────────────────────────────────────
# -XX:+UseContainerSupport   → respect Docker memory limits (not host RAM)
# -XX:MaxRAMPercentage=75.0  → use up to 75% of the container's memory limit
# -XX:+UseG1GC               → G1 garbage collector (good for web apps)
# -Dfile.encoding=UTF-8      → ensure consistent encoding for logs
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -Dfile.encoding=UTF-8"

# Start the application.
# Using the shell form so JAVA_OPTS env variable expansion works correctly.
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
