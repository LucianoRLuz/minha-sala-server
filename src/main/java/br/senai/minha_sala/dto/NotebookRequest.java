package br.senai.minha_sala.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record NotebookRequest(
        @NotNull(message = "O número do notebook deve ser informado")
        @Positive(message = "O número do notebook deve ser maior que zero")
        Integer numero
) {
}
