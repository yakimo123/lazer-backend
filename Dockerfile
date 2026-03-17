# =============================================================================
# Stage 1: Download prebuilt CLI binaries (vtracer + svg2gcode)
# ADD is preferred over curl: Docker handles caching via ETag/Last-Modified
# =============================================================================
FROM debian:bookworm-slim AS cli-downloader

# unzip is needed for the svg2gcode zip archive; tar is built-in
RUN apt-get update && apt-get install -y --no-install-recommends unzip \
    && rm -rf /var/lib/apt/lists/*

# vtracer v0.6.4 — tar.gz, binary is at archive root
ADD https://github.com/visioncortex/vtracer/releases/download/0.6.4/vtracer-x86_64-unknown-linux-musl.tar.gz /tmp/vtracer.tar.gz
RUN tar -xzf /tmp/vtracer.tar.gz -C /usr/local/bin/ \
    && chmod +x /usr/local/bin/vtracer \
    && rm /tmp/vtracer.tar.gz

# svg2gcode v0.0.17 — zip, -j strips directory structure
ADD https://github.com/sameer/svg2gcode/releases/download/cli-v0.0.17/svg2gcode_cli-v0.0.17_x86_64-unknown-linux-musl.zip /tmp/svg2gcode.zip
RUN unzip -j /tmp/svg2gcode.zip svg2gcode -d /usr/local/bin/ \
    && chmod +x /usr/local/bin/svg2gcode \
    && rm /tmp/svg2gcode.zip

# =============================================================================
# Stage 2: Build Spring Boot JAR (Maven)
# =============================================================================
FROM maven:3.9-eclipse-temurin-17-alpine AS java-builder

WORKDIR /app
COPY pom.xml .
# Download dependencies first (cached layer)
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# =============================================================================
# Stage 3: Final lightweight runtime image
# =============================================================================
FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

# musl is required to run musl-linked binaries on glibc-based Debian/Ubuntu
RUN apt-get update && apt-get install -y --no-install-recommends \
    musl \
    && rm -rf /var/lib/apt/lists/*

# Copy CLI tools from cli-downloader
COPY --from=cli-downloader /usr/local/bin/vtracer   /usr/local/bin/vtracer
COPY --from=cli-downloader /usr/local/bin/svg2gcode  /usr/local/bin/svg2gcode

# Copy Spring Boot JAR from java-builder
COPY --from=java-builder /app/target/*.jar app.jar

# Placeholder — verify CLI binaries are working
RUN vtracer --version && svg2gcode --version

RUN mkdir -p /tmp/lazer-processing

EXPOSE 8080

ENV JAVA_OPTS="-Xms128m -Xmx384m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 \
               -XX:MaxMetaspaceSize=128m -Dfile.encoding=UTF-8 \
               -Djava.security.egd=file:/dev/./urandom"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
