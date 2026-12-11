package br.unitins.tp2.resource;

import br.unitins.tp2.dto.PainelUsuarioResponseDTO;
import br.unitins.tp2.service.PainelUsuarioService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

// Painel financeiro do usuario logado (tela Inicio). Os indicadores sao calculados no servidor.
@RolesAllowed("USER")
@Path("meu-painel")
@Produces(MediaType.APPLICATION_JSON)
public class PainelUsuarioResource {

    @Inject
    PainelUsuarioService service;

    // mes = AAAA-MM (padrao: mes atual)
    @GET
    public PainelUsuarioResponseDTO painel(@QueryParam("mes") String mes) {
        return service.painel(mes);
    }
}
