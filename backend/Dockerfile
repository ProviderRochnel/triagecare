# syntax=docker/dockerfile:1
# Image commune aux trois services Spring Boot (contexte de build : backend/).
#   docker build --build-arg SERVICE=triage-service -t triagecare/triage-service backend

# --- Étape 1 : compilation du module demandé ---
FROM eclipse-temurin:21-jdk AS build
ARG SERVICE
WORKDIR /workspace

# Poms d'abord : le reactor Maven a besoin de tous les modules déclarés.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY gateway/pom.xml gateway/
COPY triage-service/pom.xml triage-service/
COPY ai-service/pom.xml ai-service/
COPY ${SERVICE}/src ${SERVICE}/src

RUN chmod +x mvnw \
    && export MAVEN_USER_HOME=/tmp/maven-home \
    && ./mvnw -B -ntp -q -pl ${SERVICE} -am package -DskipTests \
    && cp ${SERVICE}/target/${SERVICE}-*.jar application.jar \
    && java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# --- Étape 2 : image d'exécution (JRE seul, utilisateur non root) ---
FROM eclipse-temurin:21-jre
RUN groupadd --system spring && useradd --system --gid spring --no-create-home spring
WORKDIR /app

# Couches de la moins à la plus souvent modifiée, pour profiter du cache Docker.
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./

USER spring
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "-jar", "application.jar"]
