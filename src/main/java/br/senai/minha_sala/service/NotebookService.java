package br.senai.minha_sala.service;

import br.senai.minha_sala.dto.NotebookRequest;
import br.senai.minha_sala.dto.NotebookResponse;
import br.senai.minha_sala.model.Notebook;
import br.senai.minha_sala.repository.NotebookRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class NotebookService {
    private static final String NUMERO_DUPLICADO = "Já existe um notebook cadastrado com este número";

    private final NotebookRepository notebookRepository;

    /** Inicializa o serviço com o repositório de persistência de notebooks. */
    public NotebookService(NotebookRepository notebookRepository) {
        this.notebookRepository = notebookRepository;
    }

    /** Retorna todos os notebooks cadastrados. */
    public List<NotebookResponse> listar() {
        return notebookRepository.findAll().stream().map(this::toResponse).toList();
    }

    /** Busca o notebook pelo ID e lança uma resposta 404 se ele não existe. */
    public NotebookResponse buscarPorId(Long id) {
        return notebookRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notebook não encontrado"));
    }

    /** Cadastra um notebook e recusa com 409 um número de identificação já cadastrado. */
    @Transactional
    public NotebookResponse criar(NotebookRequest dados) {
        if (notebookRepository.existsByNumero(dados.numero())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, NUMERO_DUPLICADO);
        }
        try {
            return toResponse(notebookRepository.saveAndFlush(new Notebook(null, dados.numero())));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, NUMERO_DUPLICADO, e);
        }
    }

    private NotebookResponse toResponse(Notebook notebook) {
        return new NotebookResponse(notebook.getId(), notebook.getNumero());
    }
}
