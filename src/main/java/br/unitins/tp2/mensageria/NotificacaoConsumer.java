package br.unitins.tp2.mensageria;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.unitins.tp2.model.Notificacao;
import br.unitins.tp2.service.NotificacaoService;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import io.smallrye.common.annotation.Blocking;
import io.vertx.core.json.JsonObject;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

// Consome a fila fincontrol.notificacoes (todos os eventos do exchange fincontrol.eventos):
// grava a Notificacao do usuario e, nos tipos marcados com e-mail, envia o e-mail (Mailpit no dev).
// Corpo invalido lanca excecao: a mensagem e rejeitada e vai para a fila fincontrol.notificacoes.dlq.
// Falha no envio do e-mail so vai para o log (a notificacao ja foi gravada).
@ApplicationScoped
public class NotificacaoConsumer {

    private static final Logger LOG = Logger.getLogger(NotificacaoConsumer.class);

    @Inject
    NotificacaoService notificacaoService;

    @Inject
    Mailer mailer;

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "fincontrol.frontend.url")
    String frontendUrl;

    @Incoming("notificacoes-in")
    @Blocking
    public void consumir(JsonObject corpo) throws JsonProcessingException {
        EventoDominio evento = objectMapper.readValue(corpo.encode(), EventoDominio.class);
        Notificacao notificacao = notificacaoService.registrar(evento);
        if (notificacao == null) {
            LOG.warnf("Evento %s ignorado: tipo ou usuario %d inexistente", evento.tipo(), evento.idUsuario());
            return;
        }
        LOG.debugf("Notificacao %d (%s) gravada para o usuario %d", notificacao.getId(), evento.routingKey(),
                evento.idUsuario());

        if (notificacao.getTipo().isEnviaEmail())
            enviarEmail(notificacao);
    }

    private void enviarEmail(Notificacao notificacao) {
        String para = notificacao.getUsuario().getEmail();
        try {
            mailer.send(Mail.withHtml(para, EmailNotificacao.assunto(notificacao),
                    EmailNotificacao.html(notificacao, frontendUrl)));
        } catch (RuntimeException e) {
            LOG.warnf("E-mail da notificacao %d para %s nao foi enviado: %s", notificacao.getId(), para,
                    e.getMessage());
        }
    }
}
