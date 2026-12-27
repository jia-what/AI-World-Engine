FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --no-create-home awe
COPY app.jar app.jar
USER awe
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]
