FROM azul/zulu-openjdk-alpine:21-jre-latest

WORKDIR /app

COPY build/libs/order-processing-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
