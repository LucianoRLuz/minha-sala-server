package br.senai.minha_sala.service;

import br.senai.minha_sala.dto.RegraPrazoPedidoRequest;
import br.senai.minha_sala.dto.RegraPrazoPedidoResponse;
import br.senai.minha_sala.model.RegraPrazoPedido;
import br.senai.minha_sala.repository.RegraPrazoPedidoRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PrazoPedidoService {
    private final RegraPrazoPedidoRepository regraPrazoPedidoRepository;
    private final Clock relogio;

    public PrazoPedidoService(RegraPrazoPedidoRepository regraPrazoPedidoRepository, Clock relogio) {
        this.regraPrazoPedidoRepository = regraPrazoPedidoRepository;
        this.relogio = relogio;
    }

    /** Regra em vigor; se nenhuma foi cadastrada, grava a padrão (quinta-feira, 18:00, America/Fortaleza). */
    public RegraPrazoPedido regraVigente() {
        return regraPrazoPedidoRepository.findFirstByOrderByIdDesc()
                .orElseGet(() -> regraPrazoPedidoRepository.save(RegraPrazoPedido.nova(RegraPrazoPedido.DIA_PADRAO,
                        RegraPrazoPedido.HORARIO_PADRAO, RegraPrazoPedido.FUSO_PADRAO, relogio)));
    }

    public RegraPrazoPedidoResponse consultarVigente() {
        return toResponse(regraVigente());
    }

    /** Não altera a regra atual: grava uma nova, para que os pedidos já classificados mantenham a sua. */
    public RegraPrazoPedidoResponse alterar(RegraPrazoPedidoRequest dados) {
        regraVigente();
        return toResponse(regraPrazoPedidoRepository.save(
                RegraPrazoPedido.nova(dados.diaSemana(), dados.horarioLimite(), dados.fuso(), relogio)));
    }

    @Transactional(readOnly = true)
    public List<RegraPrazoPedidoResponse> historico() {
        return regraPrazoPedidoRepository.findAllByOrderByIdDesc().stream().map(PrazoPedidoService::toResponse).toList();
    }

    private static RegraPrazoPedidoResponse toResponse(RegraPrazoPedido regra) {
        return new RegraPrazoPedidoResponse(regra.getId(), regra.getDiaSemana(), regra.getHorarioLimite(),
                regra.getFuso(), regra.getVigenteDesde());
    }
}
