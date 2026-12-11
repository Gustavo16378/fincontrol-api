package br.unitins.tp2.resource;

import br.unitins.tp2.dto.RecursosPlanoResponseDTO;
import br.unitins.tp2.service.RecursosPlanoService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

// Limites e modulos do plano do usuario logado e o uso no mes atual (RN17)
@RolesAllowed("USER")
@Path("meu-plano")
@Produces(MediaType.APPLICATION_JSON)
public class MeuPlanoResource {

    @Inject
    RecursosPlanoService service;

    @GET
    @Path("/recursos")
    public RecursosPlanoResponseDTO recursos() {
        return service.recursosDoUsuarioLogado();
    }
}
