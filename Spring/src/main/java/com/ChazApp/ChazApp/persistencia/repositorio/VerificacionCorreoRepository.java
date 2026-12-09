package com.ChazApp.ChazApp.persistencia.repositorio;

import com.ChazApp.ChazApp.persistencia.entidad.VerificacionCorreo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VerificacionCorreoRepository extends JpaRepository<VerificacionCorreo, Long> {
    Optional<VerificacionCorreo> findByEmailIgnoreCase(String email);
}
