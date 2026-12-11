# Keycloak de producao (Render): PostgreSQL externo, realm e tema do FinControl importados na primeira subida.
# Build a partir da raiz do repo: docker build -f deploy/keycloak/Dockerfile .
FROM quay.io/keycloak/keycloak:26.4 AS builder
ENV KC_DB=postgres KC_HEALTH_ENABLED=true KC_HTTP_RELATIVE_PATH=/
RUN /opt/keycloak/bin/kc.sh build

FROM quay.io/keycloak/keycloak:26.4
COPY --from=builder /opt/keycloak/ /opt/keycloak/
COPY keycloak/fincontrol-realm.json /opt/keycloak/data/import/fincontrol-realm.json
COPY keycloak/themes/fincontrol /opt/keycloak/themes/fincontrol
# instancia gratuita tem 512 MB: heap pequeno, GC serial e JIT simples (medido: ~310 MB de RSS)
ENV JAVA_OPTS="-Xms64m -Xmx200m -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=48m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError -Dfile.encoding=UTF-8 -Djava.security.egd=file:/dev/urandom"
ENTRYPOINT ["/bin/sh", "-c", "exec /opt/keycloak/bin/kc.sh start --optimized --import-realm --http-enabled=true --http-port=${PORT:-8080} --proxy-headers=xforwarded --hostname-strict=false"]
