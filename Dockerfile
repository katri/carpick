# Build the JAR on the host (corporate TLS / Gradle in Docker are unreliable):
#   .\gradlew.bat prepareDocker
FROM eclipse-temurin:17-jre
WORKDIR /app

RUN useradd --system --uid 10001 carpick

COPY build/libs/*-all.jar /app/app.jar
RUN chown carpick:carpick /app/app.jar

USER carpick
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]