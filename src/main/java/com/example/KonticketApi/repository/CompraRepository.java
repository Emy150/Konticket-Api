package com.example.KonticketApi.repository;

import com.example.KonticketApi.model.Compra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CompraRepository extends JpaRepository<Compra, Long> {

    @Query("select distinct c from Compra c join c.boletos b " +
            "where b.evento.organizador.id = :organizadorId " +
            "and (:eventoId is null or b.evento.id = :eventoId) " +
            "and c.fechaHora >= :desde")
    List<Compra> buscarVentasDesde(@Param("organizadorId") Long organizadorId,
                                   @Param("eventoId") Long eventoId,
                                   @Param("desde") LocalDateTime desde);

    boolean existsByCodigoPedido(String codigoPedido);

    Optional<Compra> findByCodigoPedido(String codigoPedido);

    List<Compra> findByAsistenteCorreoIgnoreCaseOrderByFechaHoraDesc(String correo);
}