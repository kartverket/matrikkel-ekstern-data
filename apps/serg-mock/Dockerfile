# JDK image for tilgang til gradle
FROM dhi.io/eclipse-temurin:25.0.5.8.1.2-jdk-alpine-dev@sha256:4bd24844c2c34ee785464335e1ec6ca97ba09dd4881ecf90f80ab1c6ab7bdfc7 AS builder

WORKDIR /workspace
COPY . .
ARG GITHUB_USER
ARG KV_PACKAGES_PAT
RUN ./gradlew :apps:serg-mock:installDist --no-daemon

# Bruker dev image for å ha tilgang til shell
FROM dhi.io/eclipse-temurin:25.0.5.8.1.2-alpine-dev@sha256:7cd77984841a0e8aea1eb48d7cf87075d3b1dc81f4b415477d1e0534bbad28e0 AS runtime

WORKDIR /app
COPY --from=builder /workspace/apps/serg-mock/build/install/serg-mock/lib /app/lib
EXPOSE 8084
ENTRYPOINT ["java", "-cp", "/app/lib/*", "no.kartverket.serg.mock.AppKt"]
