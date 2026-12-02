package br.senai.minha_sala.controller;

import br.senai.minha_sala.dto.NotebookRequest;
import br.senai.minha_sala.dto.NotebookResponse;
import br.senai.minha_sala.dto.StatusNotebookRequest;
import br.senai.minha_sala.model.StatusNotebook;
import br.senai.minha_sala.service.NotebookService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/notebooks")
public class NotebookController {
    private final NotebookService notebookService;

    /** Inicializa o controller com o serviço responsável pelos notebooks. */
    public NotebookController(NotebookService notebookService) {
        this.notebookService = notebookService;
    }

    /** Retorna os notebooks cadastrados; o parâmetro opcional status filtra, por exemplo, só os operacionais. */
    @GetMapping
    public List<NotebookResponse> listar(@RequestParam(required = false) StatusNotebook status) {
        return notebookService.listar(status);
    }

    /** Consulta um notebook pelo ID; retorna 404 quando ele não existe. */
    @GetMapping("/{id}")
    public NotebookResponse buscarPorId(@PathVariable Long id) {
        return notebookService.buscarPorId(id);
    }

    /** Valida e cadastra um notebook, retornando 201 e sua URL no cabeçalho Location. */
    @PostMapping
    public ResponseEntity<NotebookResponse> criar(@Valid @RequestBody NotebookRequest notebook) {
        NotebookResponse criado = notebookService.criar(notebook);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    /** Altera o status do notebook (operacional, em manutenção ou baixado); retorna 404 se ele não existe. */
    @PatchMapping("/{id}/status")
    public NotebookResponse atualizarStatus(@PathVariable Long id, @Valid @RequestBody StatusNotebookRequest dados) {
        return notebookService.atualizarStatus(id, dados.status());
    }
}
