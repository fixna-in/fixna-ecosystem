# Monorepo build — requires dockerContext at repo root (see render-platform-api.yaml).
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY backend/libs/fixna-platform-common/pom.xml backend/libs/fixna-platform-common/pom.xml
COPY backend/libs/fixna-platform-common/src backend/libs/fixna-platform-common/src
COPY backend/platform-api/pom.xml backend/platform-api/pom.xml
COPY backend/platform-api/src backend/platform-api/src
RUN mvn -N -f pom.xml install \
    && mvn -f backend/libs/fixna-platform-common/pom.xml -DskipTests install \
    && mvn -f backend/platform-api/pom.xml -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN useradd --system --uid 10001 --create-home appuser \
    && apt-get update && apt-get install -y --no-install-recommends curl libcap2-bin \
    && setcap 'cap_net_bind_service=+ep' /opt/java/openjdk/bin/java \
    && rm -rf /var/lib/apt/lists/*
USER appuser
COPY --from=build /workspace/backend/platform-api/target/fixna-platform-api.jar app.jar
ENV SPRING_PROFILES_ACTIVE=prod
ENV FIXNA_APP_ENV=prod
# Must match EXPOSE + Dokploy domain port (Dokploy/Traefik targets port 80,
# same convention as the legacy APIs).
ENV SERVER_PORT=80
EXPOSE 80
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:80/api/v1/health/ready || exit 1
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-jar", "app.jar"]
