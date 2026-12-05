package com.example.KonticketApi.repository;

import com.example.KonticketApi.model.Asistente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AsistenteRepository extends JpaRepository<Asistente, Long> {

    Optional<Asistente> findByCorreo(String correo);

    boolean existsByCorreo(String correo);
}