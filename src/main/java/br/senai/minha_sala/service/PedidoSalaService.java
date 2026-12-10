package br.senai.minha_sala.service;

import br.senai.minha_sala.dto.AulaResponse;
import br.senai.minha_sala.dto.HorarioPedidoRequest;
import br.senai.minha_sala.dto.ItemLotePedidoSalaRequest;
import br.senai.minha_sala.dto.LotePedidoSalaRequest;
import br.senai.minha_sala.dto.LotePedidoSalaResponse;
import br.senai.minha_sala.dto.PedidoSalaLoteItemResponse;
import br.senai.minha_sala.dto.PedidoSalaPendenteResponse;
import br.senai.minha_sala.dto.PedidoSalaRequest;
import br.senai.minha_sala.dto.PedidoSalaResponse;
import br.senai.minha_sala.dto.RecusarLotePedidoSalaRequest;
import br.senai.minha_sala.model.Aula;
import br.senai.minha_sala.model.LotePedidoSala;
import br.senai.minha_sala.model.PedidoSala;
import br.senai.minha_sala.model.RegraPrazoPedido;
import br.senai.minha_sala.model.StatusPedido;
import br.senai.minha_sala.repository.AulaRepository;
import br.senai.minha_sala.repository.LotePedidoSalaRepository;
import br.senai.minha_sala.repository.PedidoSalaRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class PedidoSalaService {
    private final PedidoSalaRepository pedidoSalaRepository;
    private final LotePedidoSalaRepository lotePedidoSalaRepository;
    private final AulaRepository aulaRepository;
    private final SalaService salaService;
    private final PrazoPedidoService prazoPedidoService;
    private final Clock relogio;

    public PedidoSalaService(PedidoSalaRepository pedidoSalaRepository,
                             LotePedidoSalaRepository lotePedidoSalaRepository,
                             AulaRepository aulaRepository,
                             SalaService salaService,
                             PrazoPedidoService prazoPedidoService,
                             Clock relogio) {
        this.pedidoSalaRepository = pedidoSalaRepository;
        this.lotePedidoSalaRepository = lotePedidoSalaRepository;
        this.aulaRepository = aulaRepository;
        this.salaService = salaService;
        this.prazoPedidoService = prazoPedidoService;
        this.relogio = relogio;
    }

    /** Lista os pedidos de sala cadastrados, opcionalmente filtrados por status. */
    public List<PedidoSalaResponse> listar(StatusPedido status) {
        List<PedidoSala> pedidos = (status == null)
                ? pedidoSalaRepository.findAllWithAula()
                : pedidoSalaRepository.findByStatusWithAula(status);
        return pedidos.stream().map(this::toResponse).toList();
    }

    /** Lista apenas os pedidos pendentes acompanhados dos dados da aula. */
    public List<PedidoSalaPendenteResponse> listarPendentes() {
        return pedidoSalaRepository.findByStatusWithAula(StatusPedido.PENDENTE).stream()
                .map(this::toPendenteResponse)
                .toList();
    }

    /** Busca um pedido de sala pelo ID; lança 404 se não existir. */
    public PedidoSalaResponse buscarPorId(Long id) {
        return toResponse(pedidoSalaRepository.findByIdWithAula(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado")));
    }

    /** Cria um pedido de sala para o horário informado ou para o horário padrão da aula. */
    @Transactional
    public PedidoSalaResponse criar(PedidoSalaRequest dados) {
        Aula aula = aulaRepository.findById(dados.aulaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aula não encontrada"));
        LocalDate data = (dados.data() != null) ? dados.data() : aula.getData();
        LocalTime inicio = (dados.inicio() != null) ? dados.inicio() : aula.getInicio();
        LocalTime fim = (dados.fim() != null) ? dados.fim() : aula.getFim();

        // As datas ficam no fuso da unidade. A digitação é sempre do servidor; o recebimento vem do e-mail, se informado.
        RegraPrazoPedido regra = prazoPedidoService.regraVigente();
        LocalDateTime registradoEm = regra.agora(relogio);
        LocalDateTime recebidoEm = dados.recebidoEm() != null ? dados.recebidoEm() : registradoEm;
        // Pedido tardio não é bloqueado: é aceito e apenas marcado, junto com a regra e o limite usados.
        // O prazo é calculado pela data do pedido, que pode ser diferente da data da aula.
        PedidoSala pedido = new PedidoSala(null, null, aula, data, inicio, fim,
                dados.solicitante(), dados.necessidade(), StatusPedido.PENDENTE, recebidoEm, registradoEm,
                regra, regra.limiteParaAula(data), regra.isTardio(recebidoEm, data));
        return toResponse(pedidoSalaRepository.save(pedido));
    }

    /** Aprova um pedido de sala e registra a ocupação usando o horário do pedido. */
    @Transactional
    public PedidoSalaResponse aprovar(Long pedidoId, Long salaId) {
        PedidoSala pedido = pedidoSalaRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado"));
        if (pedido.getStatus() == StatusPedido.REJEITADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Um pedido rejeitado não pode ser aprovado");
        }
        if (pedidoSalaRepository.existsByAulaIdAndStatusAndIdNot(
                pedido.getAula().getId(), StatusPedido.APROVADO, pedidoId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um pedido aprovado para esta aula");
        }

        salaService.registrarAulaEmSala(
                salaId,
                pedido.getAula().getId(),
                pedido.getData(),
                pedido.getInicio(),
                pedido.getFim()
        );
        pedido.setStatus(StatusPedido.APROVADO);
        return toResponse(pedidoSalaRepository.save(pedido));
    }

    /** Recusa um pedido pendente sem ocupar a grade. */
    @Transactional
    public PedidoSalaResponse recusar(Long pedidoId) {
        PedidoSala pedido = pedidoSalaRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado"));
        if (pedido.getStatus() != StatusPedido.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Apenas pedidos pendentes podem ser recusados");
        }

        pedido.setStatus(StatusPedido.REJEITADO);
        return toResponse(pedidoSalaRepository.save(pedido));
    }

    /** Cria um lote de pedidos de sala separados por data e horário. */
    @Transactional
    public LotePedidoSalaResponse criarLote(LotePedidoSalaRequest dados) {
        Set<Long> aulaIds = dados.itens().stream()
                .map(ItemLotePedidoSalaRequest::aulaId)
                .collect(Collectors.toSet());
        Map<Long, Aula> aulasPorId = aulaRepository.findAllById(aulaIds).stream()
                .collect(Collectors.toMap(Aula::getId, Function.identity()));

        for (Long aulaId : aulaIds) {
            if (!aulasPorId.containsKey(aulaId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aula não encontrada: " + aulaId);
            }
        }

        LotePedidoSala lote = lotePedidoSalaRepository.save(
                new LotePedidoSala(null, dados.solicitante(), dados.necessidade())
        );

        RegraPrazoPedido regra = prazoPedidoService.regraVigente();
        LocalDateTime registradoEm = regra.agora(relogio);
        Set<SlotChave> slots = new HashSet<>();
        List<PedidoSala> pedidos = new ArrayList<>();
        for (ItemLotePedidoSalaRequest item : dados.itens()) {
            Aula aula = aulasPorId.get(item.aulaId());
            LocalDate data = (item.data() != null) ? item.data() : aula.getData();
            LocalTime inicio = (item.inicio() != null) ? item.inicio() : aula.getInicio();
            LocalTime fim = (item.fim() != null) ? item.fim() : aula.getFim();

            if (!slots.add(new SlotChave(aula.getId(), data, inicio, fim))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "O lote contém itens duplicados para a mesma aula, data e horário");
            }
            pedidos.add(new PedidoSala(null, lote, aula, data, inicio, fim,
                    dados.solicitante(), dados.necessidade(), StatusPedido.PENDENTE, registradoEm, registradoEm,
                    regra, regra.limiteParaAula(data), regra.isTardio(registradoEm, data)));
        }

        List<PedidoSala> salvos = pedidoSalaRepository.saveAll(pedidos);
        return toLoteResponse(lote, salvos);
    }

    /** Lista todos os lotes de pedidos de sala com suas ocorrências. */
    public List<LotePedidoSalaResponse> listarLotes() {
        List<LotePedidoSala> lotes = lotePedidoSalaRepository.findAllByOrderByIdAsc();
        Map<Long, List<PedidoSala>> pedidosPorLote = pedidoSalaRepository.findAllWithLoteAndAula().stream()
                .collect(Collectors.groupingBy(
                        p -> p.getLote().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
        return lotes.stream()
                .map(lote -> toLoteResponse(lote, pedidosPorLote.getOrDefault(lote.getId(), List.of())))
                .toList();
    }

    /** Consulta um lote de pedidos de sala pelo ID; lança 404 se não existir. */
    public LotePedidoSalaResponse buscarLotePorId(Long loteId) {
        LotePedidoSala lote = lotePedidoSalaRepository.findById(loteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lote de pedidos não encontrado"));
        List<PedidoSala> pedidos = pedidoSalaRepository.findByLoteIdWithAula(loteId);
        return toLoteResponse(lote, pedidos);
    }

    /** Recusa um lote inteiro (apenas pendentes) ou ocorrências filtradas por datas e/ou horários específicos. */
    @Transactional
    public LotePedidoSalaResponse recusarLote(Long loteId, RecusarLotePedidoSalaRequest dados) {
        LotePedidoSala lote = lotePedidoSalaRepository.findByIdForUpdate(loteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lote de pedidos não encontrado"));
        List<PedidoSala> pedidos = pedidoSalaRepository.findByLoteIdForUpdateWithAula(loteId);

        Set<LocalDate> datasAlvo = (dados != null && dados.datas() != null) ? Set.copyOf(dados.datas()) : Set.of();
        List<HorarioPedidoRequest> horariosAlvo = (dados != null && dados.horarios() != null) ? dados.horarios() : List.of();
        boolean possuiFiltro = !datasAlvo.isEmpty() || !horariosAlvo.isEmpty();

        List<PedidoSala> selecionados;
        if (possuiFiltro) {
            for (LocalDate data : datasAlvo) {
                boolean encontrada = pedidos.stream().anyMatch(p -> p.getData().equals(data));
                if (!encontrada) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "A data informada não pertence ao lote: " + data);
                }
            }
            for (HorarioPedidoRequest horario : horariosAlvo) {
                boolean encontrado = pedidos.stream().anyMatch(p -> correspondeHorario(p, horario));
                if (!encontrado) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "O horário informado não pertence ao lote: "
                                    + horario.data() + " " + horario.inicio() + "-" + horario.fim());
                }
            }

            selecionados = pedidos.stream()
                    .filter(p -> datasAlvo.contains(p.getData())
                            || horariosAlvo.stream().anyMatch(h -> correspondeHorario(p, h)))
                    .toList();

            boolean possuiNaoPendente = selecionados.stream()
                    .anyMatch(p -> p.getStatus() != StatusPedido.PENDENTE);
            if (possuiNaoPendente) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Não é possível recusar ocorrências já aprovadas ou rejeitadas");
            }
        } else {
            selecionados = pedidos.stream()
                    .filter(p -> p.getStatus() == StatusPedido.PENDENTE)
                    .toList();
            if (selecionados.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Não há pedidos pendentes para recusar neste lote");
            }
        }

        for (PedidoSala pedido : selecionados) {
            pedido.setStatus(StatusPedido.REJEITADO);
        }
        pedidoSalaRepository.saveAll(selecionados);
        return toLoteResponse(lote, pedidos);
    }

    private boolean correspondeHorario(PedidoSala pedido, HorarioPedidoRequest horario) {
        return pedido.getData().equals(horario.data())
                && pedido.getInicio().equals(horario.inicio())
                && pedido.getFim().equals(horario.fim());
    }

    private PedidoSalaResponse toResponse(PedidoSala pedido) {
        Long loteId = (pedido.getLote() != null) ? pedido.getLote().getId() : null;
        return new PedidoSalaResponse(
                pedido.getId(),
                loteId,
                pedido.getAula().getId(),
                pedido.getData(),
                pedido.getInicio(),
                pedido.getFim(),
                pedido.getSolicitante(),
                pedido.getNecessidade(),
                pedido.getStatus(),
                pedido.getRecebidoEm(),
                pedido.getRegistradoEm(),
                regraPrazoId(pedido),
                pedido.getPrazoLimite(),
                pedido.isTardio()
        );
    }

    private PedidoSalaPendenteResponse toPendenteResponse(PedidoSala pedido) {
        Long loteId = (pedido.getLote() != null) ? pedido.getLote().getId() : null;
        return new PedidoSalaPendenteResponse(
                pedido.getId(),
                loteId,
                toAulaResponse(pedido.getAula()),
                pedido.getData(),
                pedido.getInicio(),
                pedido.getFim(),
                pedido.getSolicitante(),
                pedido.getNecessidade(),
                pedido.getStatus(),
                pedido.getRecebidoEm(),
                pedido.getRegistradoEm(),
                regraPrazoId(pedido),
                pedido.getPrazoLimite(),
                pedido.isTardio()
        );
    }

    private static Long regraPrazoId(PedidoSala pedido) {
        return pedido.getRegraPrazo() == null ? null : pedido.getRegraPrazo().getId();
    }

    private LotePedidoSalaResponse toLoteResponse(LotePedidoSala lote, List<PedidoSala> pedidos) {
        List<PedidoSalaLoteItemResponse> itens = pedidos.stream()
                .map(p -> new PedidoSalaLoteItemResponse(
                        p.getId(),
                        toAulaResponse(p.getAula()),
                        p.getData(),
                        p.getInicio(),
                        p.getFim(),
                        p.getStatus()
                ))
                .toList();
        return new LotePedidoSalaResponse(lote.getId(), lote.getSolicitante(), lote.getNecessidade(), itens);
    }

    private AulaResponse toAulaResponse(Aula aula) {
        return new AulaResponse(
                aula.getId(),
                aula.getTurma().getId(),
                aula.getDocente(),
                aula.getData(),
                aula.getInicio(),
                aula.getFim(),
                aula.getRecursoObrigatorio()
        );
    }

    private record SlotChave(Long aulaId, LocalDate data, LocalTime inicio, LocalTime fim) {}
}
