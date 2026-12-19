# Fixed to one exact image each, so nobody else's change gets into ours. scripts/check.sh uses the same Maven.
FROM maven:3.9.16-eclipse-temurin-25@sha256:93b8a14ea2f412782e4e842651273b4d903e35cc496284f178fbbe2d67d00976 AS build
WORKDIR /src
COPY pom.xml .
COPY app app
COPY fake-opera fake-opera
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

# The base image gets the fixes of its system late, so we take them ourselves.
# pebble starts services, and we have only one. Without it there is less to keep safe.
FROM eclipse-temurin:25-jre@sha256:daac5882d913911e9e6a8636545b89fa774963a97a2f18f57825d288246ff15a AS runtime
RUN apt-get update -q && apt-get upgrade -qy && rm -rf /var/lib/apt/lists/* /usr/bin/pebble \
    && useradd --system --uid 10001 app
WORKDIR /app
USER 10001

# Only for the demo on one machine: docker build --target fake-opera
FROM runtime AS fake-opera
COPY --from=build /src/fake-opera/target/lib lib
COPY --from=build /src/fake-opera/target/fake-opera.jar lib/
EXPOSE 8090 8091
ENTRYPOINT ["java", "-cp", "lib/*", "am.hhovhann.fakeopera.FakeOperaDemo"]

# The default: the app itself, without the fake.
FROM runtime AS app
COPY --from=build /src/app/target/app.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
