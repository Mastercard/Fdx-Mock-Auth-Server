FROM maven:3.9-eclipse-temurin-17 as build
ARG MAVEN_OPTS="-Dorg.slf4j.simpleLogger.log.org.apache.maven.cli.transfer.Slf4jMavenTransferListener=WARN -Dorg.slf4j.simpleLogger.showDateTime=true -Djava.awt.headless=true"

COPY pom.xml /usr/src
WORKDIR /usr/src
COPY . /usr/src
RUN mvn -B package -Dmaven.test.skip=true

FROM eclipse-temurin:17-jre-jammy as deploy

# Minimal JRE image (no curl/less installed, by design). Health is exposed by the
# application itself — GET /health, /startupStatus, /livenessProbe — for orchestrator
# probes; there is no curl-based container HEALTHCHECK, so dropping curl is intentional.

RUN useradd --home-dir /usr/src --create-home --shell /bin/sh app
USER app

WORKDIR /usr/src/app

COPY --from=build /usr/src/target/fdx-mock-auth-server-*.jar app.jar
COPY src/main/resources /usr/src/app/src/main/resources

CMD ["java", "--add-opens", "java.base/java.io=ALL-UNNAMED", "-jar", "app.jar"]
EXPOSE 8080 8081

