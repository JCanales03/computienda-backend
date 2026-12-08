package com.computienda.backend.repository;

import com.computienda.backend.model.Boleta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BoletaRepository extends JpaRepository<Boleta, Long> {

    List<Boleta> findAllByOrderByFechaDescIdDesc();

    List<Boleta> findByUsuarioIdOrderByFechaDescIdDesc(Long usuarioId);

    boolean existsByUsuarioId(Long usuarioId);
}
