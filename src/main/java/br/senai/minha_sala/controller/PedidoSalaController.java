package br.senai.minha_sala.controller;

import br.senai.minha_sala.dto.AprovarPedidoSalaRequest;
import br.senai.minha_sala.dto.LotePedidoSalaRequest;
import br.senai.minha_sala.dto.LotePedidoSalaResponse;
import br.senai.minha_sala.dto.PedidoSalaPendenteResponse;
import br.senai.minha_sala.dto.PedidoSalaRequest;
import br.senai.minha_sala.dto.PedidoSalaResponse;
import br.senai.minha_sala.dto.RecusarLotePedidoSalaRequest;
import br.senai.minha_sala.model.StatusPedido;
import br.senai.minha_sala.service.PedidoSalaService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/pedidos-sala")
public class PedidoSalaController {
    private final PedidoSalaService pedidoSalaService;

    /** Inicializa o controller com o serviço responsável pelos pedidos de sala. */
    public PedidoSalaController(PedidoSalaService pedidoSalaService) {
        this.pedidoSalaService = pedidoSalaService;
    }

    /** Lista os pedidos de sala cadastrados, com filtro opcional por status. */
    @GetMapping
    public List<PedidoSalaResponse> listar(@RequestParam(required = false) StatusPedido status) {
        return pedidoSalaService.listar(status);
    }

    /** Lista apenas os pedidos pendentes acompanhados dos dados completos da aula. */
    @GetMapping("/pendentes")
    public List<PedidoSalaPendenteResponse> listarPendentes() {
        return pedidoSalaService.listarPendentes();
    }

    /** Lista todos os lotes de pedidos de sala e suas ocorrências. */
    @GetMapping("/lotes")
    public List<LotePedidoSalaResponse> listarLotes() {
        return pedidoSalaService.listarLotes();
    }

    /** Consulta um lote de pedidos de sala pelo ID; retorna 404 se ele não existir. */
    @GetMapping("/lotes/{loteId}")
    public LotePedidoSalaResponse buscarLotePorId(@PathVariable Long loteId) {
        return pedidoSalaService.buscarLotePorId(loteId);
    }

    /** Consulta um pedido de sala pelo ID; retorna 404 se ele não existir. */
    @GetMapping("/{id}")
    public PedidoSalaResponse buscarPorId(@PathVariable Long id) {
        return pedidoSalaService.buscarPorId(id);
    }

    /** Cria um novo pedido de sala pendente para o horário informado ou padrão da aula. */
    @PostMapping
    public ResponseEntity<PedidoSalaResponse> criar(@Valid @RequestBody PedidoSalaRequest dados) {
        PedidoSalaResponse criado = pedidoSalaService.criar(dados);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    /** Cria um lote de pedidos de sala separados por data e horário. */
    @PostMapping("/lotes")
    public ResponseEntity<LotePedidoSalaResponse> criarLote(@Valid @RequestBody LotePedidoSalaRequest dados) {
        LotePedidoSalaResponse criado = pedidoSalaService.criarLote(dados);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{loteId}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    /** Aprova um pedido de sala pendente e registra a ocupação na sala informada. */
    @PostMapping("/{id}/aprovar")
    public PedidoSalaResponse aprovar(@PathVariable Long id,
                                      @Valid @RequestBody AprovarPedidoSalaRequest dados) {
        return pedidoSalaService.aprovar(id, dados.salaId());
    }

    /** Recusa um pedido pendente sem ocupar a grade. */
    @PostMapping("/{id}/recusar")
    public PedidoSalaResponse recusar(@PathVariable Long id) {
        return pedidoSalaService.recusar(id);
    }

    /** Recusa ocorrências pendentes de um lote (todas ou filtradas por datas e/ou horários). */
    @PostMapping("/lotes/{loteId}/recusar")
    public LotePedidoSalaResponse recusarLote(@PathVariable Long loteId,
                                              @Valid @RequestBody(required = false) RecusarLotePedidoSalaRequest dados) {
        return pedidoSalaService.recusarLote(loteId, dados);
    }
}
