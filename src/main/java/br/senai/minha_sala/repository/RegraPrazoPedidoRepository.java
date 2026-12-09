package br.senai.minha_sala.repository;

import br.senai.minha_sala.model.RegraPrazoPedido;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegraPrazoPedidoRepository extends JpaRepository<RegraPrazoPedido, Long> {
    /** A regra vigente é a mais recente. */
    Optional<RegraPrazoPedido> findFirstByOrderByIdDesc();

    List<RegraPrazoPedido> findAllByOrderByIdDesc();
}
