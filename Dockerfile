# Portfolio demo. Build only the application and use disposable data.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN mkdir -p data && chown -R 10001:0 /app
COPY --from=build /build/target/*.jar /app/demo.jar
USER 10001
ENV HOME=/app/data
ENV JAVA_TOOL_OPTIONS="-Xms48m -Xmx240m -XX:MaxMetaspaceSize=140m -XX:ActiveProcessorCount=2 -Djava.awt.headless=true -Duser.home=/app/data" OPEN_BROWSER=false SERVER_FORWARD_HEADERS_STRATEGY=framework
ENV SPRING_PROFILES_ACTIVE=demo
EXPOSE 10000
CMD ["sh", "-c", "exec java -jar demo.jar --server.address=0.0.0.0 --server.port=${PORT:-10000}"]

