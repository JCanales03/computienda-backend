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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;
    @Mock
    private CategoriaRepository categoriaRepository;
    @Mock
    private DetalleBoletaRepository detalleBoletaRepository;

    private ProductoService productoService;
    private Categoria categoria;

    @BeforeEach
    void setUp() {
        productoService = new ProductoService(productoRepository, categoriaRepository, detalleBoletaRepository);
        categoria = new Categoria("Notebooks", null);
        categoria.setId(1L);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private ProductoRequest request(String codigo, Integer stockCritico, Long categoriaId) {
        return new ProductoRequest(codigo, "Notebook X", "desc", 500000, 10, stockCritico, null, categoriaId);
    }

    @Test
    void crearNormalizaCodigoAplicaStockCriticoPorDefectoYAsignaCategoria() {
        when(productoRepository.existsByCodigoIgnoreCase("PROD-900")).thenReturn(false);

        ProductoResponse respuesta = productoService.crear(request(" prod-900 ", null, 1L));

        assertEquals("PROD-900", respuesta.codigo());
        assertEquals(5, respuesta.stockCritico());
        assertEquals("Notebooks", respuesta.categoria());
        assertEquals(1L, respuesta.categoriaId());
    }

    @Test
    void crearConCodigoDuplicadoLanzaConflicto() {
        when(productoRepository.existsByCodigoIgnoreCase("PROD-001")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> productoService.crear(request("PROD-001", 3, 1L)));
        verify(productoRepository, never()).save(any(Producto.class));
    }

    @Test
    void crearConCategoriaInexistenteLanzaReglaDeNegocio() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ReglaNegocioException.class, () -> productoService.crear(request("PROD-777", 3, 99L)));
    }

    @Test
    void actualizarProductoInexistenteLanzaNoEncontrado() {
        when(productoRepository.findById(50L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> productoService.actualizar(50L, request("PROD-1", 3, 1L)));
    }

    @Test
    void actualizarConCodigoDeOtroProductoLanzaConflicto() {
        Producto existente = new Producto();
        existente.setId(7L);
        when(productoRepository.findById(7L)).thenReturn(Optional.of(existente));
        when(productoRepository.existsByCodigoIgnoreCaseAndIdNot("PROD-002", 7L)).thenReturn(true);

        assertThrows(ConflictoException.class, () -> productoService.actualizar(7L, request("PROD-002", 3, 1L)));
    }

    @Test
    void noSePuedeEliminarUnProductoConVentas() {
        Producto existente = new Producto();
        existente.setId(7L);
        when(productoRepository.findById(7L)).thenReturn(Optional.of(existente));
        when(detalleBoletaRepository.existsByProductoId(7L)).thenReturn(true);

        assertThrows(ConflictoException.class, () -> productoService.eliminar(7L));
        verify(productoRepository, never()).delete(any(Producto.class));
    }

    @Test
    void eliminaProductoSinVentas() {
        Producto existente = new Producto();
        existente.setId(8L);
        when(productoRepository.findById(8L)).thenReturn(Optional.of(existente));
        when(detalleBoletaRepository.existsByProductoId(8L)).thenReturn(false);

        productoService.eliminar(8L);

        verify(productoRepository).delete(existente);
    }
}
