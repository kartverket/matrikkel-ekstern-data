# JDK image for tilgang til gradle
FROM dhi.io/eclipse-temurin:25.0.5.8.1.2-jdk-alpine-dev@sha256:1431fa00d920f25aed3d4c907880bf99aed4b0d2d5004fe014d97ff31a54bd62 AS builder

WORKDIR /workspace
COPY . .
ARG GITHUB_USER
ARG KV_PACKAGES_PAT
RUN ./gradlew :apps:serg-mock:installDist --no-daemon

# Bruker dev image for å ha tilgang til shell
FROM dhi.io/eclipse-temurin:25.0.5.8.1.2-alpine-dev@sha256:800dddbffa399ea671f8065edf29598665b69df46bc742e0e2b3b18f1f83822f AS runtime

WORKDIR /app
COPY --from=builder /workspace/apps/serg-mock/build/install/serg-mock/lib /app/lib
EXPOSE 8084
ENTRYPOINT ["java", "-cp", "/app/lib/*", "no.kartverket.serg.mock.AppKt"]
