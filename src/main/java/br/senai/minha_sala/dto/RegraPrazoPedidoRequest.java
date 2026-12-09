package br.senai.minha_sala.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;

public record RegraPrazoPedidoRequest(
        @NotNull(message = "O dia da semana do prazo deve ser informado")
        DayOfWeek diaSemana,

        @NotNull(message = "O horário limite deve ser informado")
        LocalTime horarioLimite,

        @NotBlank(message = "O fuso da unidade deve ser informado")
        @Size(max = 64, message = "O fuso deve ter no máximo 64 caracteres")
        String fuso
) {
    public RegraPrazoPedidoRequest {
        if (fuso != null) fuso = fuso.strip();
    }

    @AssertTrue(message = "O fuso deve ser um identificador válido, como America/Fortaleza")
    public boolean isFusoValido() {
        if (fuso == null || fuso.isBlank()) return true;
        try {
            ZoneId.of(fuso);
            return true;
        } catch (DateTimeException e) {
            return false;
        }
    }
}
