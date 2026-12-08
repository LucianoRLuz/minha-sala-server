package br.senai.minha_sala.dto;

import br.senai.minha_sala.model.StatusNotebook;
import jakarta.validation.constraints.NotNull;

public record StatusNotebookRequest(
        @NotNull(message = "O status do notebook deve ser informado")
        StatusNotebook status
) {
}
