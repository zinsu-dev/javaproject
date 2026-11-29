# Campus Courier backend — production image.
# Multi-stage: Maven builds the jar, then only the JRE + jar ship.
# (Uses the official Maven image so the Maven Wrapper isn't needed.)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
RUN mvn -q -DskipTests package && ls -lh /app/target/*.jar
# ^ The ls fails the build LOUDLY if no jar was produced, instead of
#   shipping an image that dies mysteriously at startup.

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/campus-courier-0.0.1-SNAPSHOT.jar app.jar
# Pxxl (and similar sandboxes) run containers with a minimal PATH that
# does NOT include /opt/java/openjdk/bin where Temurin installs Java.
# A symlink into /usr/local/bin (always on PATH) makes `java` resolvable
# regardless of what PATH the runtime enforces.
RUN ln -s /opt/java/openjdk/bin/java /usr/local/bin/java && java -version
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
