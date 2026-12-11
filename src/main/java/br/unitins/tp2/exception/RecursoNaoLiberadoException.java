package br.unitins.tp2.exception;

// O plano do usuario nao inclui o recurso (RN17): responde 403 com Problem
public class RecursoNaoLiberadoException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public RecursoNaoLiberadoException(String message) {
        super(message);
    }
}
