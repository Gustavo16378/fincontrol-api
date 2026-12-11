# Imagem da API para deploy em nuvem (Render): compila dentro do container, sem depender do target/ local.
# Uso local: docker build -t fincontrol-api . && docker run --env-file .env -p 8080:8080 fincontrol-api
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src/ src/
RUN ./mvnw -q -B package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /deployments
COPY --from=build /app/target/quarkus-app/lib/ lib/
COPY --from=build /app/target/quarkus-app/*.jar ./
COPY --from=build /app/target/quarkus-app/app/ app/
COPY --from=build /app/target/quarkus-app/quarkus/ quarkus/
EXPOSE 8080
# instancia gratuita tem 512 MB: heap limitado e GC serial
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Dquarkus.http.host=0.0.0.0"
CMD ["sh", "-c", "exec java $JAVA_OPTS -Dquarkus.http.port=${PORT:-8080} -jar quarkus-run.jar"]
