package br.unitins.tp2.mensageria;

import java.util.concurrent.CompletableFuture;

import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.eclipse.microprofile.reactive.messaging.Message;
import org.eclipse.microprofile.reactive.messaging.OnOverflow;
import org.jboss.logging.Logger;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.smallrye.reactive.messaging.rabbitmq.OutgoingRabbitMQMetadata;
import io.vertx.core.json.JsonObject;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;

// Leva os eventos de dominio ao RabbitMQ (exchange topic fincontrol.eventos, canal eventos-out).
// Os services disparam um evento CDI (Event<EventoDominio>); este observador so roda DEPOIS do commit
// (AFTER_SUCCESS): transacao desfeita nao publica nada. Sem transacao ativa, publica na hora.
// RabbitMQ fora do ar nao derruba a operacao: a falha so vai para o log.
@ApplicationScoped
public class PublicadorEventos {

    private static final Logger LOG = Logger.getLogger(PublicadorEventos.class);

    @Inject
    @Channel("eventos-out")
    @OnOverflow(value = OnOverflow.Strategy.BUFFER, bufferSize = 512)
    Emitter<JsonObject> emitter;

    @Inject
    ObjectMapper objectMapper;

    void aoConfirmar(@Observes(during = TransactionPhase.AFTER_SUCCESS) EventoDominio evento) {
        publicar(evento);
    }

    public void publicar(EventoDominio evento) {
        String routingKey = evento.routingKey();
        try {
            JsonObject corpo = new JsonObject(objectMapper.writeValueAsString(evento));
            OutgoingRabbitMQMetadata metadata = OutgoingRabbitMQMetadata.builder()
                    .withRoutingKey(routingKey)
                    .withContentType("application/json")
                    .withDeliveryMode(2)
                    .build();
            Message<JsonObject> mensagem = Message.of(corpo)
                    .withAck(() -> CompletableFuture.completedFuture(null))
                    .withNack(erro -> {
                        LOG.warnf("Evento %s (usuario %d) nao foi publicado: %s", routingKey, evento.idUsuario(),
                                erro.getMessage());
                        return CompletableFuture.completedFuture(null);
                    })
                    .addMetadata(metadata);
            emitter.send(mensagem);
        } catch (JsonProcessingException | RuntimeException e) {
            LOG.warnf(e, "Evento %s (usuario %d) nao foi publicado", routingKey, evento.idUsuario());
        }
    }
}
