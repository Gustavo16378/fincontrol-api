package br.unitins.tp2.resource;

import br.unitins.tp2.dto.SimulacaoIrpfRequestDTO;
import br.unitins.tp2.dto.SimulacaoIrpfResponseDTO;
import br.unitins.tp2.service.SimuladorIrpfService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

// Simulador de IRPF (RN10) do usuario logado. Plano sem liberaFiscal responde 403 (RN17).
@RolesAllowed("USER")
@Path("irpf")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SimuladorIrpfResource {

    @Inject
    SimuladorIrpfService service;

    @POST
    @Path("/simulacao")
    public SimulacaoIrpfResponseDTO simular(SimulacaoIrpfRequestDTO simulacao) {
        return service.simular(simulacao);
    }
}
