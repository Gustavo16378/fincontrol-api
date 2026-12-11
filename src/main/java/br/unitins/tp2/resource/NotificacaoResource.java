package br.unitins.tp2.resource;

import br.unitins.tp2.dto.NotificacaoResponseDTO;
import br.unitins.tp2.dto.PageResponse;
import br.unitins.tp2.dto.TotalResponseDTO;
import br.unitins.tp2.mapper.NotificacaoResponseMapper;
import br.unitins.tp2.service.NotificacaoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

// Notificacoes do usuario logado, geradas pelo consumidor da fila fincontrol.notificacoes (RabbitMQ)
@RolesAllowed("USER")
@Path("notificacoes")
@Produces(MediaType.APPLICATION_JSON)
public class NotificacaoResource {

    @Inject
    NotificacaoService service;

    // mais novas primeiro
    @GET
    public PageResponse<NotificacaoResponseDTO> buscar(
            @QueryParam("somenteNaoLidas") @DefaultValue("false") boolean somenteNaoLidas,
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("pageSize") @DefaultValue("10") int pageSize) {
        return PageResponse.of(service.buscar(somenteNaoLidas, page, pageSize), page, pageSize,
                service.contar(somenteNaoLidas), NotificacaoResponseMapper::toResponse);
    }

    // badge do sino
    @GET
    @Path("/nao-lidas")
    public TotalResponseDTO contarNaoLidas() {
        return new TotalResponseDTO(service.contarNaoLidas());
    }

    @PATCH
    @Path("/{id: \\d+}/leitura")
    public void marcarComoLida(@PathParam("id") Long id) {
        service.marcarComoLida(id);
    }

    @PATCH
    @Path("/leitura")
    public void marcarTodasComoLidas() {
        service.marcarTodasComoLidas();
    }
}
