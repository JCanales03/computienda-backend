package com.computienda.backend.service;

import com.computienda.backend.model.Producto;
import com.computienda.backend.repository.ProductoRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

// Capa de servicio encargada de la logica de negocio para productos
@Service
public class ProductoService {

    private final ProductoRepository productoRepository;

    // Inyeccion de dependencias por constructor
    public ProductoService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    // Retorna el listado completo de productos registrados
    public List<Producto> listarTodos() {
        return productoRepository.findAll();
    }

    // Busca un producto por su ID
    public Optional<Producto> buscarPorId(Long id) {
        return productoRepository.findById(id);
    }

    // Guarda un nuevo producto en la base de datos
    public Producto guardar(Producto producto) {
        return productoRepository.save(producto);
    }

    // Actualiza los campos de un producto existente si el ID coincide
    public Optional<Producto> actualizar(Long id, Producto datosNuevos) {
        return productoRepository.findById(id).map(productoExistente -> {
            productoExistente.setCodigo(datosNuevos.getCodigo());
            productoExistente.setNombre(datosNuevos.getNombre());
            productoExistente.setDescripcion(datosNuevos.getDescripcion());
            productoExistente.setPrecio(datosNuevos.getPrecio());
            productoExistente.setStock(datosNuevos.getStock());
            productoExistente.setStockCritico(datosNuevos.getStockCritico());
            productoExistente.setImagen(datosNuevos.getImagen());
            productoExistente.setCategoria(datosNuevos.getCategoria());
            return productoRepository.save(productoExistente);
        });
    }

    // Elimina un producto por su ID y retorna true si existia
    public boolean eliminar(Long id) {
        if (productoRepository.existsById(id)) {
            productoRepository.deleteById(id);
            return true;
        }
        return false;
    }
}