package br.unitins.tp2.resource;

import br.unitins.tp2.dto.GeracaoRecorrenciaResponseDTO;
import br.unitins.tp2.dto.PageResponse;
import br.unitins.tp2.dto.RecorrenciaRequestDTO;
import br.unitins.tp2.dto.RecorrenciaResponseDTO;
import br.unitins.tp2.mapper.RecorrenciaResponseMapper;
import br.unitins.tp2.service.RecorrenciaService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

// Lancamentos recorrentes do usuario logado. Plano sem o modulo responde 403 em todas as rotas (RN17).
@RolesAllowed("USER")
@Path("recorrencias")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RecorrenciaResource {

    @Inject
    RecorrenciaService service;

    @GET
    public PageResponse<RecorrenciaResponseDTO> buscar(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("pageSize") @DefaultValue("10") int pageSize) {
        return PageResponse.of(service.buscar(page, pageSize), page, pageSize, service.contar(),
                RecorrenciaResponseMapper::toResponse);
    }

    @GET
    @Path("/{id: \\d+}")
    public RecorrenciaResponseDTO buscarPorId(@PathParam("id") Long id) {
        return RecorrenciaResponseMapper.toResponse(service.buscarPorId(id));
    }

    @POST
    public RecorrenciaResponseDTO criar(RecorrenciaRequestDTO recorrencia) {
        return RecorrenciaResponseMapper.toResponse(service.criar(recorrencia));
    }

    @PUT
    @Path("/{id: \\d+}")
    public RecorrenciaResponseDTO alterar(@PathParam("id") Long id, RecorrenciaRequestDTO recorrencia) {
        return RecorrenciaResponseMapper.toResponse(service.alterar(id, recorrencia));
    }

    // as transacoes ja geradas continuam (sem o vinculo)
    @DELETE
    @Path("/{id: \\d+}")
    public void excluir(@PathParam("id") Long id) {
        service.excluir(id);
    }

    // botao "Gerar lancamentos pendentes": cria as transacoes vencidas ate hoje. Sem corpo.
    @POST
    @Path("/geracao")
    @Consumes(MediaType.WILDCARD)
    public GeracaoRecorrenciaResponseDTO gerar() {
        return new GeracaoRecorrenciaResponseDTO(service.gerarPendentes());
    }
}
