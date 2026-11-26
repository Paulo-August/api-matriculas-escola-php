FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn --batch-mode --no-transfer-progress clean package

FROM tomcat:10.1-jre17-temurin
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /build/target/sistema-matriculas.war /usr/local/tomcat/webapps/ROOT.war
ENV API_BASE_URL=http://api/api
EXPOSE 8080
