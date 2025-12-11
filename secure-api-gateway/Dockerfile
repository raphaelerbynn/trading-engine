FROM azul/zulu-openjdk-alpine:21-jre-latest
 
WORKDIR /app
 
EXPOSE 8080
 
COPY ./app/build/libs/*.jar app.jar
 
ENTRYPOINT ["java", "-jar", "./app.jar"]
