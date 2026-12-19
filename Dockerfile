FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
COPY app app
COPY fake-opera fake-opera
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

# Only for the demo on one machine: docker build --target fake-opera
FROM eclipse-temurin:25-jre AS fake-opera
RUN useradd --system --uid 10001 app
WORKDIR /app
COPY --from=build /src/fake-opera/target/lib lib
COPY --from=build /src/fake-opera/target/fake-opera.jar lib/
USER 10001
EXPOSE 8090 8091
ENTRYPOINT ["java", "-cp", "lib/*", "am.hhovhann.fakeopera.FakeOperaDemo"]

# The default: the app itself, without the fake.
FROM eclipse-temurin:25-jre AS app
RUN useradd --system --uid 10001 app
WORKDIR /app
COPY --from=build /src/app/target/app.jar app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
