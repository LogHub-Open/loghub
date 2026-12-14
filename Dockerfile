# Imagem única: UI (Vite) servida pelo Spring Boot como estático.
FROM --platform=$BUILDPLATFORM node:22-alpine AS ui
WORKDIR /ui
COPY ui/package*.json ./
RUN npm ci
COPY ui/ ./
RUN npm run build

FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-17 AS server
WORKDIR /server
COPY server/pom.xml ./
RUN mvn -q dependency:go-offline
COPY server/src ./src
COPY --from=ui /ui/dist ./src/main/resources/static
RUN mvn -q -DskipTests package

# Sem RUN neste estágio: o build multi-arch não precisa de emulação.
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=server /server/target/*.jar app.jar
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
# SQLite em /data/loghub.db (ver application.properties). VOLUME também cria a pasta.
VOLUME /data
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
