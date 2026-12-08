package br.senai.minha_sala.repository;

import br.senai.minha_sala.model.Notebook;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotebookRepository extends JpaRepository<Notebook, Long> {
    boolean existsByNumero(Integer numero);
}
