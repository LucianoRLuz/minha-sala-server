package br.senai.minha_sala.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record LotePedidoSalaRequest(
        @NotEmpty(message = "Informe ao menos um item para o lote")
        List<@Valid @NotNull(message = "O item do lote não pode ser nulo") ItemLotePedidoSalaRequest> itens,

        @NotBlank(message = "O solicitante deve ser informado")
        @Size(max = 255, message = "O solicitante deve ter no máximo 255 caracteres")
        String solicitante,

        @NotBlank(message = "A necessidade de sala deve ser informada")
        @Size(max = 1000, message = "A necessidade deve ter no máximo 1000 caracteres")
        String necessidade
) {
    public LotePedidoSalaRequest {
        if (solicitante != null) solicitante = solicitante.strip();
        if (necessidade != null) necessidade = necessidade.strip();
    }
}
