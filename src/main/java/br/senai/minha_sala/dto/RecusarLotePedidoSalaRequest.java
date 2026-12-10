package br.senai.minha_sala.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record RecusarLotePedidoSalaRequest(
        List<@NotNull(message = "A data informada não pode ser nula") LocalDate> datas,

        List<@Valid @NotNull(message = "O horário informado não pode ser nulo") HorarioPedidoRequest> horarios
) {}
