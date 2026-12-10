package br.senai.minha_sala.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public record HorarioPedidoRequest(
        @NotNull(message = "A data deve ser informada")
        LocalDate data,

        @NotNull(message = "O horário de início deve ser informado")
        LocalTime inicio,

        @NotNull(message = "O horário de fim deve ser informado")
        LocalTime fim
) {
    @AssertTrue(message = "O horário de fim deve ser posterior ao horário de início")
    public boolean isFimPosteriorAoInicio() {
        return inicio == null || fim == null || fim.isAfter(inicio);
    }
}
