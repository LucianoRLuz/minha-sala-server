package br.senai.minha_sala.service;

import br.senai.minha_sala.dto.NotebookRequest;
import br.senai.minha_sala.dto.NotebookResponse;
import br.senai.minha_sala.model.Notebook;
import br.senai.minha_sala.model.StatusNotebook;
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

    /** Retorna os notebooks cadastrados; com status informado, somente os que estão nesse status. */
    public List<NotebookResponse> listar(StatusNotebook status) {
        List<Notebook> notebooks = status == null
                ? notebookRepository.findAll()
                : notebookRepository.findByStatus(status);
        return notebooks.stream().map(this::toResponse).toList();
    }

    /** Busca o notebook pelo ID e lança uma resposta 404 se ele não existe. */
    public NotebookResponse buscarPorId(Long id) {
        return toResponse(buscarEntidade(id));
    }

    /** Cadastra um notebook e recusa com 409 um número de identificação já cadastrado. */
    @Transactional
    public NotebookResponse criar(NotebookRequest dados) {
        if (notebookRepository.existsByNumero(dados.numero())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, NUMERO_DUPLICADO);
        }
        try {
            return toResponse(notebookRepository.saveAndFlush(new Notebook(null, dados.numero(), StatusNotebook.OPERACIONAL)));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, NUMERO_DUPLICADO, e);
        }
    }

    /** Marca o notebook como operacional, em manutenção ou baixado; retorna 404 se ele não existe. */
    @Transactional
    public NotebookResponse atualizarStatus(Long id, StatusNotebook status) {
        Notebook notebook = buscarEntidade(id);
        notebook.setStatus(status);
        return toResponse(notebookRepository.save(notebook));
    }

    private Notebook buscarEntidade(Long id) {
        return notebookRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notebook não encontrado"));
    }

    private NotebookResponse toResponse(Notebook notebook) {
        return new NotebookResponse(notebook.getId(), notebook.getNumero(), notebook.getStatus());
    }
}
