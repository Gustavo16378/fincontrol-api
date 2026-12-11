package br.unitins.tp2.mensageria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import br.unitins.tp2.model.TipoNotificacao;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.util.Moeda;

class EventosTest {

    @Test
    void routingKeyEOTipoEmMinusculasComPonto() {
        assertEquals("transacao.criada", TipoNotificacao.TRANSACAO_CRIADA.getRoutingKey());
        assertEquals("meta.alerta", TipoNotificacao.META_ALERTA.getRoutingKey());
        assertEquals("pagamento.aprovado", TipoNotificacao.PAGAMENTO_APROVADO.getRoutingKey());
        assertEquals("boas.vindas", TipoNotificacao.BOAS_VINDAS.getRoutingKey());
        assertEquals("pagamento.aprovado", Eventos.pagamentoAprovado(1L, "Essencial", BigDecimal.TEN).routingKey());
    }

    @Test
    void soOsTiposMarcadosMandamEmail() {
        assertTrue(TipoNotificacao.BOAS_VINDAS.isEnviaEmail());
        assertTrue(TipoNotificacao.META_ESTOURADA.isEnviaEmail());
        assertFalse(TipoNotificacao.TRANSACAO_CRIADA.isEnviaEmail());
        assertFalse(TipoNotificacao.RECORRENCIA_GERADA.isEnviaEmail());
    }

    @Test
    void transacaoCriadaTemValorECategoria() {
        EventoDominio evento = Eventos.transacaoCriada(2L, TipoTransacao.DESPESA, new BigDecimal("1234.5"),
                "Alimentação");
        assertEquals("TRANSACAO_CRIADA", evento.tipo());
        assertEquals(2L, evento.idUsuario());
        assertEquals("Despesa de R$ 1.234,50 lançada em Alimentação.", evento.mensagem());
        assertEquals("/transacoes", evento.link());
    }

    @Test
    void trocaAgendadaDizQuandoVale() {
        EventoDominio evento = Eventos.trocaAgendada(2L, "Gratuito", LocalDate.of(2027, 2, 1), true);
        assertEquals("ASSINATURA_ALTERADA", evento.tipo());
        assertTrue(evento.mensagem().contains("01/02/2027"), evento.mensagem());
    }

    @Test
    void recusaNaUltimaTentativaAvisaAVoltaAoGratuito() {
        assertTrue(Eventos.pagamentoRecusado(2L, "Essencial", BigDecimal.ONE, 3, 3).mensagem()
                .contains("voltou ao plano Gratuito"));
        assertTrue(Eventos.pagamentoRecusado(2L, "Essencial", BigDecimal.ONE, 1, 3).mensagem()
                .contains("tentada de novo"));
    }

    @Test
    void tipoDesconhecidoNaoQuebra() {
        EventoDominio evento = new EventoDominio("OUTRO", 1L, "t", "m", null, null);
        assertNull(evento.tipoNotificacao());
        assertEquals("desconhecido", evento.routingKey());
    }

    @Test
    void moedaNoFormatoBrasileiro() {
        assertEquals("R$ 0,00", Moeda.formatar(null));
        assertEquals("R$ 39,90", Moeda.formatar(new BigDecimal("39.9")));
        assertEquals("R$ 12.345,68", Moeda.formatar(new BigDecimal("12345.678")));
    }
}
