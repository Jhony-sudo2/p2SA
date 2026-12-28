FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /workspace
COPY pom.xml ./
COPY src src
# El caché conserva las dependencias descargadas entre construcciones.
RUN --mount=type=cache,id=maven-empadronamiento,target=/root/.m2 mvn -B -DskipTests package

FROM eclipse-temurin:21-jre

WORKDIR /app
RUN useradd --system --uid 10001 --create-home appuser
COPY --from=build /workspace/target/empadronamiento-0.0.1-SNAPSHOT.jar /app/app.jar
USER appuser
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
