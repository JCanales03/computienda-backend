package com.computienda.backend.service;

import com.computienda.backend.dto.ProductoRequest;
import com.computienda.backend.dto.ProductoResponse;
import com.computienda.backend.exception.ConflictoException;
import com.computienda.backend.exception.RecursoNoEncontradoException;
import com.computienda.backend.exception.ReglaNegocioException;
import com.computienda.backend.model.Categoria;
import com.computienda.backend.model.Producto;
import com.computienda.backend.repository.CategoriaRepository;
import com.computienda.backend.repository.DetalleBoletaRepository;
import com.computienda.backend.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Logica de negocio de productos: catalogo (publico) y mantenedor (solo Administrador). */
@Service
@Transactional(readOnly = true)
public class ProductoService {

    static final int STOCK_CRITICO_POR_DEFECTO = 5;

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final DetalleBoletaRepository detalleBoletaRepository;

    public ProductoService(ProductoRepository productoRepository, CategoriaRepository categoriaRepository,
                           DetalleBoletaRepository detalleBoletaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.detalleBoletaRepository = detalleBoletaRepository;
    }

    public List<ProductoResponse> listar() {
        return productoRepository.findAll().stream()
                .map(ProductoResponse::desde)
                .toList();
    }

    public ProductoResponse obtener(Long id) {
        return ProductoResponse.desde(buscar(id));
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest request) {
        String codigo = request.codigo().trim().toUpperCase(Locale.ROOT);
        if (productoRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ConflictoException("Ya existe un producto registrado con este código.");
        }
        Producto producto = new Producto();
        aplicarDatos(producto, request, codigo);
        return ProductoResponse.desde(productoRepository.save(producto));
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest request) {
        Producto producto = buscar(id);
        String codigo = request.codigo().trim().toUpperCase(Locale.ROOT);
        if (productoRepository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new ConflictoException("Ya existe otro producto registrado con este código.");
        }
        aplicarDatos(producto, request, codigo);
        return ProductoResponse.desde(productoRepository.save(producto));
    }

    @Transactional
    public void eliminar(Long id) {
        Producto producto = buscar(id);
        if (detalleBoletaRepository.existsByProductoId(id)) {
            throw new ConflictoException("No se puede eliminar: el producto tiene ventas asociadas.");
        }
        productoRepository.delete(producto);
    }

    private Producto buscar(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado."));
    }

    private void aplicarDatos(Producto producto, ProductoRequest request, String codigo) {
        Categoria categoria = categoriaRepository.findById(request.categoriaId())
                .orElseThrow(() -> new ReglaNegocioException("La categoría indicada no existe."));

        producto.setCodigo(codigo);
        producto.setNombre(request.nombre().trim());
        producto.setDescripcion(request.descripcion() == null || request.descripcion().isBlank()
                ? null : request.descripcion().trim());
        producto.setPrecio(request.precio());
        producto.setStock(request.stock());
        producto.setStockCritico(request.stockCritico() != null ? request.stockCritico() : STOCK_CRITICO_POR_DEFECTO);
        producto.setImagen(request.imagen() == null || request.imagen().isBlank() ? null : request.imagen().trim());
        producto.setCategoria(categoria);
    }
}
