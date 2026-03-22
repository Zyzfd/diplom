FROM harbor.zyzf.space/dockerhub/library/maven:3-eclipse-temurin-21-alpine as build
RUN mkdir -p /home/app
WORKDIR /home/app

COPY pom.xml /home/app
COPY src /home/app/src

RUN mvn clean:clean compiler:compile resources:testResources compiler:testCompile jar:jar spring-boot:repackage

FROM harbor.zyzf.space/dockerhub/library/amazoncorretto:21-alpine
WORKDIR /app

RUN apk add --no-cache curl

COPY --from=build /home/app/target/wol-relay-0.0.1-SNAPSHOT.jar app.jar

ARG DEBUG=false

HEALTHCHECK --interval=10s --timeout=3s --start-period=20s --retries=3 \
  CMD curl -f http://localhost:${WOL_RELAY_SERVER_PORT:-8081}/actuator/health || exit 1

CMD java -jar /app/app.jar --spring.application.name=wol-relay --debug=$DEBUG
