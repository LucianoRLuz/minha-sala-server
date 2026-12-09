package br.senai.minha_sala.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.time.LocalTime;

public record ItemLotePedidoSalaRequest(
        @NotNull(message = "A aula deve ser informada")
        @Positive(message = "O ID da aula deve ser positivo")
        Long aulaId,

        LocalDate data,
        LocalTime inicio,
        LocalTime fim
) {
    @AssertTrue(message = "Os horários de início e fim devem ser informados em conjunto")
    public boolean isIntervaloCompleto() {
        return (inicio == null) == (fim == null);
    }

    @AssertTrue(message = "O horário de fim deve ser posterior ao horário de início")
    public boolean isFimPosteriorAoInicio() {
        return inicio == null || fim == null || fim.isAfter(inicio);
    }
}
