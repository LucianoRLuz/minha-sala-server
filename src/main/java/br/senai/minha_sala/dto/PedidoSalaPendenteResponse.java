package br.senai.minha_sala.dto;

import br.senai.minha_sala.model.StatusPedido;
import java.time.LocalDateTime;

public record PedidoSalaPendenteResponse(
        Long id,
        AulaResponse aula,
        String solicitante,
        String necessidade,
        StatusPedido status,
        LocalDateTime recebidoEm,
        LocalDateTime registradoEm,
        Long regraPrazoId,
        LocalDateTime prazoLimite,
        boolean tardio
) {}
