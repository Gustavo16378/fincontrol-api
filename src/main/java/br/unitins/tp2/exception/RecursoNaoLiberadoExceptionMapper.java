package br.unitins.tp2.exception;

import java.time.OffsetDateTime;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

// Recurso fora do plano (RN17): 403 com o motivo no detail, para o front mostrar "Ver planos"
@Provider
@ApplicationScoped
public class RecursoNaoLiberadoExceptionMapper implements ExceptionMapper<RecursoNaoLiberadoException> {

    @Context
    UriInfo uri;

    @ConfigProperty(name = "problem.base-url")
    String baseUrl;

    @Override
    public Response toResponse(RecursoNaoLiberadoException e) {
        var p = new Problem();
        p.type = baseUrl + "/errors/plan-feature";
        p.title = "Recurso não incluído no plano";
        p.status = Response.Status.FORBIDDEN.getStatusCode();
        p.detail = e.getMessage();
        p.instance = (uri != null ? uri.getRequestUri().getPath() : null);
        p.timestamp = OffsetDateTime.now();

        return Response.status(p.status).type("application/problem+json").entity(p).build();
    }
}
