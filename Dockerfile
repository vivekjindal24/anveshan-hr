FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
RUN mvn -B -q -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre-noble
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system hrms && useradd --system --gid hrms --home /app hrms
WORKDIR /app
COPY --from=build /workspace/target/hrms-*.jar /app/hrms.jar
RUN mkdir -p /var/lib/hrms/files && chown -R hrms:hrms /app /var/lib/hrms
USER hrms
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseG1GC -Duser.timezone=UTC"
ENTRYPOINT ["java", "-jar", "/app/hrms.jar"]
