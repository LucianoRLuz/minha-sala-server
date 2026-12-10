package br.senai.minha_sala.repository;

import br.senai.minha_sala.model.LotePedidoSala;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LotePedidoSalaRepository extends JpaRepository<LotePedidoSala, Long> {
    List<LotePedidoSala> findAllByOrderByIdAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM LotePedidoSala l WHERE l.id = :loteId")
    Optional<LotePedidoSala> findByIdForUpdate(@Param("loteId") Long loteId);
}
