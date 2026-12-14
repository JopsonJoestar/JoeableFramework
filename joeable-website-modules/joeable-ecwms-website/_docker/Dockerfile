FROM eclipse-temurin:21-jre

WORKDIR /app
COPY target/joeable-ecwms-website-*.jar /app/app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
