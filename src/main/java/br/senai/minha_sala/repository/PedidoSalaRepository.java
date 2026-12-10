package br.senai.minha_sala.repository;

import br.senai.minha_sala.model.PedidoSala;
import br.senai.minha_sala.model.StatusPedido;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PedidoSalaRepository extends JpaRepository<PedidoSala, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PedidoSala p JOIN FETCH p.aula LEFT JOIN FETCH p.lote WHERE p.id = :pedidoId")
    Optional<PedidoSala> findByIdForUpdate(@Param("pedidoId") Long pedidoId);

    @Query("SELECT p FROM PedidoSala p JOIN FETCH p.aula LEFT JOIN FETCH p.lote WHERE p.id = :pedidoId")
    Optional<PedidoSala> findByIdWithAula(@Param("pedidoId") Long pedidoId);

    @Query("SELECT p FROM PedidoSala p JOIN FETCH p.aula LEFT JOIN FETCH p.lote ORDER BY p.id")
    List<PedidoSala> findAllWithAula();

    @Query("""
            SELECT p FROM PedidoSala p
            JOIN FETCH p.aula a
            JOIN FETCH a.turma
            LEFT JOIN FETCH p.lote
            WHERE p.status = :status
            ORDER BY p.id
            """)
    List<PedidoSala> findByStatusWithAula(@Param("status") StatusPedido status);

    @Query("""
            SELECT p FROM PedidoSala p
            JOIN FETCH p.aula a
            JOIN FETCH a.turma
            JOIN FETCH p.lote l
            WHERE l.id = :loteId
            ORDER BY p.data, p.inicio, p.id
            """)
    List<PedidoSala> findByLoteIdWithAula(@Param("loteId") Long loteId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM PedidoSala p
            JOIN FETCH p.aula a
            JOIN FETCH a.turma
            JOIN FETCH p.lote l
            WHERE l.id = :loteId
            ORDER BY p.data, p.inicio, p.id
            """)
    List<PedidoSala> findByLoteIdForUpdateWithAula(@Param("loteId") Long loteId);

    @Query("""
            SELECT p FROM PedidoSala p
            JOIN FETCH p.aula a
            JOIN FETCH a.turma
            JOIN FETCH p.lote l
            ORDER BY l.id, p.data, p.inicio, p.id
            """)
    List<PedidoSala> findAllWithLoteAndAula();

    boolean existsByAulaIdAndStatusAndIdNot(Long aulaId, StatusPedido status, Long id);
}
