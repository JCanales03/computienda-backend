package com.computienda.backend.repository;

import com.computienda.backend.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Repositorio JPA que gestiona las consultas SQL hacia la tabla productos
@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {

    // Consulta derivada para filtrar productos por categoria sin distinguir mayusculas
    List<Producto> findByCategoriaIgnoreCase(String categoria);
}