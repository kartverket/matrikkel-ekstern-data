# JDK image for tilgang til gradle
FROM dhi.io/eclipse-temurin:25.0.5.8.1.2-jdk-alpine-dev@sha256:66b7b8c1360b38e6341cfe67ea7b290225dafc4dcba85e596547702193afe2a9 AS builder

WORKDIR /workspace
COPY . .
ARG GITHUB_USER
ARG KV_PACKAGES_PAT
RUN ./gradlew :apps:serg-mock:installDist --no-daemon

# Bruker dev image for å ha tilgang til shell
FROM dhi.io/eclipse-temurin:25.0.5.8.1.2-alpine-dev@sha256:3bbf48a5b9261475cd782351fc36877b7bb2c86a92b99600edc21e53bb307b6e AS runtime

WORKDIR /app
COPY --from=builder /workspace/apps/serg-mock/build/install/serg-mock/lib /app/lib
EXPOSE 8084
ENTRYPOINT ["java", "-cp", "/app/lib/*", "no.kartverket.serg.mock.AppKt"]
