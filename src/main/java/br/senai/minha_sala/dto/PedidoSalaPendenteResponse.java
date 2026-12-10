package br.senai.minha_sala.dto;

import br.senai.minha_sala.model.StatusPedido;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record PedidoSalaPendenteResponse(
        Long id,
        Long loteId,
        AulaResponse aula,
        LocalDate data,
        LocalTime inicio,
        LocalTime fim,
        String solicitante,
        String necessidade,
        StatusPedido status,
        LocalDateTime recebidoEm,
        LocalDateTime registradoEm,
        Long regraPrazoId,
        LocalDateTime prazoLimite,
        boolean tardio
) {}
