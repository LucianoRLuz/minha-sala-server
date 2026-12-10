package br.senai.minha_sala.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record PedidoSalaRequest(
        @NotNull(message = "A aula deve ser informada")
        @Positive(message = "O ID da aula deve ser positivo")
        Long aulaId,

        LocalDate data,
        LocalTime inicio,
        LocalTime fim,

        @NotBlank(message = "O solicitante deve ser informado")
        @Size(max = 255, message = "O solicitante deve ter no máximo 255 caracteres")
        String solicitante,

        @NotBlank(message = "A necessidade de sala deve ser informada")
        @Size(max = 1000, message = "A necessidade deve ter no máximo 1000 caracteres")
        String necessidade,

        /** Quando a mensagem foi recebida. Opcional: sem ele, vale o momento do registro. */
        @PastOrPresent(message = "O recebimento da mensagem não pode estar no futuro")
        LocalDateTime recebidoEm
) {
    public PedidoSalaRequest {
        if (solicitante != null) solicitante = solicitante.strip();
        if (necessidade != null) necessidade = necessidade.strip();
    }

    @AssertTrue(message = "Os horários de início e fim devem ser informados em conjunto")
    public boolean isIntervaloCompleto() {
        return (inicio == null) == (fim == null);
    }

    @AssertTrue(message = "O horário de fim deve ser posterior ao horário de início")
    public boolean isFimPosteriorAoInicio() {
        return inicio == null || fim == null || fim.isAfter(inicio);
    }
}
