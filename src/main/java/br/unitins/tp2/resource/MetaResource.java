package br.unitins.tp2.resource;

import java.util.List;

import br.unitins.tp2.dto.MetaRequestDTO;
import br.unitins.tp2.dto.MetaResponseDTO;
import br.unitins.tp2.service.MetaService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

// Metas de gastos por categoria do usuario logado (RN02). Lista sem paginacao: poucas por mes.
@RolesAllowed("USER")
@Path("metas")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MetaResource {

    @Inject
    MetaService service;

    // mes = AAAA-MM (padrao: mes atual)
    @GET
    public List<MetaResponseDTO> listar(@QueryParam("mes") String mes) {
        return service.listar(mes);
    }

    @GET
    @Path("/{id: \\d+}")
    public MetaResponseDTO buscar(@PathParam("id") Long id) {
        return service.buscar(id);
    }

    @POST
    public MetaResponseDTO criar(MetaRequestDTO meta) {
        return service.criar(meta);
    }

    @PUT
    @Path("/{id: \\d+}")
    public MetaResponseDTO alterar(@PathParam("id") Long id, MetaRequestDTO meta) {
        return service.alterar(id, meta);
    }

    @DELETE
    @Path("/{id: \\d+}")
    public void excluir(@PathParam("id") Long id) {
        service.excluir(id);
    }

    // copia as metas de um mes (de) para outro (para), sem repetir categoria; devolve as do destino
    // sem corpo: aceita qualquer Content-Type (o front pode nao mandar nenhum)
    @POST
    @Path("/copia")
    @Consumes(MediaType.WILDCARD)
    public List<MetaResponseDTO> copiar(@QueryParam("de") String de, @QueryParam("para") String para) {
        return service.copiar(de, para);
    }
}
