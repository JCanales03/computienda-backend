package com.computienda.backend.repository;

import com.computienda.backend.model.DetalleBoleta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DetalleBoletaRepository extends JpaRepository<DetalleBoleta, Long> {

    /** Indica si el producto ya fue vendido (no se puede eliminar si tiene ventas asociadas). */
    boolean existsByProductoId(Long productoId);
}
