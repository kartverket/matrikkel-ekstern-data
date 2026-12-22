# JDK image for tilgang til gradle
FROM dhi.io/eclipse-temurin:25.0.5.8.1.2-jdk-alpine-dev@sha256:62f1dc21b94a9d1fa22a697726f0e3d36ee5a0321ebf742e2529fd3744d5baa8 AS builder

WORKDIR /workspace
COPY . .
ARG GITHUB_USER
ARG KV_PACKAGES_PAT
RUN ./gradlew :apps:serg-mock:installDist --no-daemon

# Bruker dev image for å ha tilgang til shell
FROM dhi.io/eclipse-temurin:25.0.5.8.1.2-alpine-dev@sha256:7f5a2ff96480172d489c9061b5612fccb4c73daddfad7116eb3f3a2a96bb594e AS runtime

WORKDIR /app
COPY --from=builder /workspace/apps/serg-mock/build/install/serg-mock/lib /app/lib
EXPOSE 8084
ENTRYPOINT ["java", "-cp", "/app/lib/*", "no.kartverket.serg.mock.AppKt"]
