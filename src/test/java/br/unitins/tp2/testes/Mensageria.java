package br.unitins.tp2.testes;

import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.eclipse.microprofile.reactive.messaging.Message;

import io.smallrye.reactive.messaging.memory.InMemoryConnector;
import io.smallrye.reactive.messaging.rabbitmq.OutgoingRabbitMQMetadata;
import io.vertx.core.json.JsonObject;

// Ajuda dos testes com os canais em memoria (perfil %test): o que foi publicado em eventos-out e a
// entrega de um evento na fila de notificacoes (notificacoes-in), como o RabbitMQ faria.
public final class Mensageria {

    private Mensageria() {
    }

    // eventos publicados (corpo JSON) com a routing key de cada um
    public record Publicado(String routingKey, JsonObject corpo) {
    }

    public static List<Publicado> publicados(InMemoryConnector connector) {
        List<? extends Message<Object>> recebidas = connector.<Object>sink("eventos-out").received();
        return recebidas.stream()
                .map(m -> new Publicado(m.getMetadata(OutgoingRabbitMQMetadata.class)
                        .map(OutgoingRabbitMQMetadata::getRoutingKey).orElse(null), (JsonObject) m.getPayload()))
                .toList();
    }

    public static List<Publicado> publicados(InMemoryConnector connector, String routingKey) {
        return publicados(connector).stream().filter(p -> routingKey.equals(p.routingKey())).toList();
    }

    public static void limpar(InMemoryConnector connector) {
        connector.sink("eventos-out").clear();
    }

    // entrega no consumidor tudo o que foi publicado (exchange -> fila com "#")
    public static void entregarPublicados(InMemoryConnector connector) {
        publicados(connector).forEach(p -> connector.source("notificacoes-in").send(p.corpo()));
    }

    // o consumidor roda numa thread de trabalho: espera a condicao por ate 10 s
    public static void aguardar(BooleanSupplier condicao) {
        long limite = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (!condicao.getAsBoolean()) {
            if (System.nanoTime() > limite)
                throw new AssertionError("condição não atingida em 10 s");
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError(e);
            }
        }
    }
}
