package br.unitins.tp2.service;

import java.util.List;

import br.unitins.tp2.mensageria.EventoDominio;
import br.unitins.tp2.model.Notificacao;

// Notificacoes do usuario logado (RN12) e a gravacao feita pelo consumidor da fila
public interface NotificacaoService {

    List<Notificacao> buscar(boolean somenteNaoLidas, int page, int pageSize);
    long contar(boolean somenteNaoLidas);
    long contarNaoLidas();
    void marcarComoLida(long id);
    void marcarTodasComoLidas();

    // grava a notificacao de um evento recebido do RabbitMQ; null se o usuario nao existe mais
    Notificacao registrar(EventoDominio evento);
}
