package br.unitins.tp2.resource;

import br.unitins.tp2.dto.CupomValidoResponseDTO;
import br.unitins.tp2.dto.MinhaAssinaturaResponseDTO;
import br.unitins.tp2.dto.MinhaTrocaPlanoResponseDTO;
import br.unitins.tp2.dto.PageResponse;
import br.unitins.tp2.dto.PagamentoResponseDTO;
import br.unitins.tp2.dto.TrocaPlanoDTO;
import br.unitins.tp2.mapper.MinhaAssinaturaResponseMapper;
import br.unitins.tp2.mapper.PagamentoResponseMapper;
import br.unitins.tp2.service.MinhaAssinaturaService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

// Area do cliente: a propria assinatura, o checkout (troca de plano com pagamento simulado, RN15/RN16),
// o cancelamento e o historico de pagamentos. Sempre do usuario logado.
@RolesAllowed("USER")
@Path("minha-assinatura")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MinhaAssinaturaResource {

    @Inject
    MinhaAssinaturaService service;

    @GET
    public MinhaAssinaturaResponseDTO buscar() {
        return MinhaAssinaturaResponseMapper.toResponse(service.buscar());
    }

    // valida o cupom digitado no checkout (idPlano opcional: confere se vale para o plano escolhido)
    @GET
    @Path("/cupons/{codigo}")
    public CupomValidoResponseDTO validarCupom(@PathParam("codigo") String codigo,
            @QueryParam("idPlano") Long idPlano) {
        return service.validarCupom(codigo, idPlano);
    }

    // previa da troca (efeito, credito, valor cobrado agora e proxima cobranca) sem alterar nada
    @POST
    @Path("/troca/simulacao")
    public MinhaTrocaPlanoResponseDTO simularTroca(TrocaPlanoDTO troca) {
        return MinhaAssinaturaResponseMapper.toResponse(service.simularTroca(troca));
    }

    @POST
    @Path("/troca")
    public MinhaTrocaPlanoResponseDTO trocarPlano(TrocaPlanoDTO troca) {
        return MinhaAssinaturaResponseMapper.toResponse(service.trocarPlano(troca));
    }

    // desfaz a troca agendada para a proxima cobranca
    @DELETE
    @Path("/troca")
    @Consumes(MediaType.WILDCARD)
    public MinhaAssinaturaResponseDTO desfazerTroca() {
        return MinhaAssinaturaResponseMapper.toResponse(service.desfazerTroca());
    }

    // volta ao Gratuito na proxima cobranca (ou na hora, com pagamento recusado pendente). Sem corpo.
    @POST
    @Path("/cancelamento")
    @Consumes(MediaType.WILDCARD)
    public MinhaTrocaPlanoResponseDTO cancelarPlanoPago() {
        return MinhaAssinaturaResponseMapper.toResponse(service.cancelarPlanoPago());
    }

    @GET
    @Path("/pagamentos")
    public PageResponse<PagamentoResponseDTO> buscarPagamentos(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("pageSize") @DefaultValue("10") int pageSize) {
        return PageResponse.of(service.buscarPagamentos(page, pageSize), page, pageSize, service.contarPagamentos(),
                PagamentoResponseMapper::toResponse);
    }
}
