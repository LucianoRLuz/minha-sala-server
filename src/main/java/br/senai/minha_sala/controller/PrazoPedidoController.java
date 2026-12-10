package br.senai.minha_sala.controller;

import br.senai.minha_sala.dto.RegraPrazoPedidoRequest;
import br.senai.minha_sala.dto.RegraPrazoPedidoResponse;
import br.senai.minha_sala.service.PrazoPedidoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/prazo-pedidos-sala")
public class PrazoPedidoController {
    private final PrazoPedidoService prazoPedidoService;

    /** Inicializa o controller com o serviço do prazo semanal de pedidos. */
    public PrazoPedidoController(PrazoPedidoService prazoPedidoService) {
        this.prazoPedidoService = prazoPedidoService;
    }

    /** Retorna a regra de prazo em vigor. */
    @GetMapping
    public RegraPrazoPedidoResponse consultarVigente() {
        return prazoPedidoService.consultarVigente();
    }

    /** Define um novo dia, horário e fuso para o prazo; as regras anteriores ficam no histórico. */
    @PutMapping
    public RegraPrazoPedidoResponse alterar(@Valid @RequestBody RegraPrazoPedidoRequest dados) {
        return prazoPedidoService.alterar(dados);
    }

    /** Lista todas as regras já usadas, da mais recente para a mais antiga. */
    @GetMapping("/historico")
    public List<RegraPrazoPedidoResponse> historico() {
        return prazoPedidoService.historico();
    }
}
