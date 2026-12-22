FROM dhi.io/eclipse-temurin:25.0.5.8.1.2-alpine@sha256:c7d9c7caa81a80a830898429dae15527e0df9c7e45ee24400e4ab46cad9b3dd5 AS runtime

COPY apps/sefrak-sync/build/install/sefrak-sync/lib /app/lib

EXPOSE 8090

ENTRYPOINT ["java", "-cp", "/app/lib/*", "no.kartverket.matrikkel.sefraksync.MainKt"]
