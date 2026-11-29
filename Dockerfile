# Campus Courier backend — production image.
# Multi-stage: Maven builds the jar, then only the JRE + jar ship.
# (Uses the official Maven image so the Maven Wrapper isn't needed.)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/campus-courier-0.0.1-SNAPSHOT.jar app.jar
# Render injects $PORT at runtime; the app reads it via server.port.
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
