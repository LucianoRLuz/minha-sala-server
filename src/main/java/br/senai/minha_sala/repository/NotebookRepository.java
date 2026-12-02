package br.senai.minha_sala.repository;

import br.senai.minha_sala.model.Notebook;
import br.senai.minha_sala.model.StatusNotebook;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotebookRepository extends JpaRepository<Notebook, Long> {
    boolean existsByNumero(Integer numero);

    List<Notebook> findByStatus(StatusNotebook status);
}
