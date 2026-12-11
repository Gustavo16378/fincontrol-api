package br.unitins.tp2.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import br.unitins.tp2.exception.ValidationException;
import br.unitins.tp2.model.Assinatura;
import br.unitins.tp2.model.Plano;
import br.unitins.tp2.model.StatusAssinatura;

class RegrasPlanoTest {

    private static Plano plano(String nome) {
        Plano p = new Plano();
        p.setNome(nome);
        return p;
    }

    private static Assinatura assinatura(Plano plano, StatusAssinatura status) {
        Assinatura a = new Assinatura();
        a.setPlano(plano);
        a.setStatus(status);
        return a;
    }

    @Test
    void valeOPlanoDaAssinaturaAtivaOuPendente() {
        Plano gratuito = plano("Gratuito");
        Plano pago = plano("Essencial");
        assertSame(pago, RegrasPlano.vigente(assinatura(pago, StatusAssinatura.ATIVA), gratuito));
        assertSame(pago, RegrasPlano.vigente(assinatura(pago, StatusAssinatura.PENDENTE), gratuito));
        assertSame(gratuito, RegrasPlano.vigente(assinatura(pago, StatusAssinatura.CANCELADA), gratuito));
        assertSame(gratuito, RegrasPlano.vigente(null, gratuito));
    }

    @Test
    void limiteDeTransacoesPorMes() {
        assertNull(RegrasPlano.motivoLimiteTransacoes(50, 49, 1));
        assertEquals("Seu plano permite até 50 transações por mês. Troque de plano para lançar mais.",
                RegrasPlano.motivoLimiteTransacoes(50, 50, 1));
    }

    @Test
    void limiteDeMetasContaAsNovas() {
        assertNull(RegrasPlano.motivoLimiteMetas(1, 0, 1));
        assertEquals("Seu plano permite até 1 meta por mês. Troque de plano para criar mais.",
                RegrasPlano.motivoLimiteMetas(1, 1, 1));
        // copia de 3 metas com 8 de 10 usadas
        assertEquals("Seu plano permite até 10 metas por mês. Troque de plano para criar mais.",
                RegrasPlano.motivoLimiteMetas(10, 8, 3));
    }

    @Test
    void erroDeLimiteNoCampoPlano() {
        ValidationException erro = RegrasPlano.erroDeLimite("motivo");
        assertEquals("plano", erro.getFieldErrors().get(0).field);
        assertEquals("motivo", erro.getMessage());
    }
}
