package br.senai.minha_sala.dto;

import br.senai.minha_sala.model.StatusNotebook;

public record NotebookResponse(Long id, Integer numero, StatusNotebook status) {
}
