FROM harbor.zyzf.space/dockerhub/library/maven:3-eclipse-temurin-21-alpine as build
RUN mkdir -p /home/app
WORKDIR /home/app

COPY pom.xml /home/app
COPY src /home/app/src
COPY mvnw /home/app/mvnw
COPY .mvn /home/app/.mvn

ARG DB_URL=jdbc:postgresql://109.197.199.134:5432/lazydev
ARG DB_USER=postgres
ARG DB_PASSWORD=gAiCyfGGv5TywE

ENV DB_URL=${DB_URL}
ENV DB_USER=${DB_USER}
ENV DB_PASSWORD=${DB_PASSWORD}

RUN ./mvnw clean:clean compiler:compile resources:testResources compiler:testCompile jar:jar spring-boot:repackage

FROM harbor.zyzf.space/dockerhub/library/amazoncorretto:21-alpine
WORKDIR /app

RUN apk add --no-cache curl openssh sshpass

COPY --from=build /home/app/target/server-0.0.1-SNAPSHOT.jar app.jar

ARG DB_URL=jdbc:postgresql://109.197.199.134:5432/lazydev
ARG DB_USER=postgres
ARG DB_PASSWORD=gAiCyfGGv5TywE
ARG DEBUG=true

HEALTHCHECK --interval=10s --timeout=3s --start-period=20s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

CMD java -jar /app/app.jar --spring.datasource.username=$DB_USER \
  --spring.datasource.password=$DB_PASSWORD \
  --spring.datasource.url=$DB_URL \
  --spring.jpa.hibernate.ddl-auto=update \
  --spring.application.name=server \
  --spring.jpa.properties.hibernate.jdbc.lob.non_contextual_creation=true \
  --debug=$DEBUG
