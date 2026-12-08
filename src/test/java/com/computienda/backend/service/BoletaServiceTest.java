package com.computienda.backend.service;

import com.computienda.backend.dto.BoletaRequest;
import com.computienda.backend.dto.BoletaResponse;
import com.computienda.backend.dto.ItemBoletaRequest;
import com.computienda.backend.exception.AccesoDenegadoException;
import com.computienda.backend.exception.RecursoNoEncontradoException;
import com.computienda.backend.exception.ReglaNegocioException;
import com.computienda.backend.model.Boleta;
import com.computienda.backend.model.DetalleBoleta;
import com.computienda.backend.model.Producto;
import com.computienda.backend.model.Rol;
import com.computienda.backend.model.Usuario;
import com.computienda.backend.repository.BoletaRepository;
import com.computienda.backend.repository.ProductoRepository;
import com.computienda.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BoletaServiceTest {

    @Mock
    private BoletaRepository boletaRepository;
    @Mock
    private ProductoRepository productoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    private BoletaService boletaService;
    private Usuario cliente;
    private Usuario otroCliente;
    private Usuario vendedor;
    private Producto notebook;
    private Producto mouse;

    @BeforeEach
    void setUp() {
        boletaService = new BoletaService(boletaRepository, productoRepository, usuarioRepository, new CuponService());

        cliente = usuario(1L, "cliente@gmail.com", Rol.CLIENTE);
        otroCliente = usuario(2L, "otro@gmail.com", Rol.CLIENTE);
        vendedor = usuario(3L, "vendedor@computienda.cl", Rol.VENDEDOR);
        notebook = producto(10L, "PROD-001", "Notebook", 100000, 5);
        mouse = producto(11L, "PROD-002", "Mouse", 20000, 10);

        when(usuarioRepository.findByCorreoIgnoreCase("cliente@gmail.com")).thenReturn(Optional.of(cliente));
        when(usuarioRepository.findByCorreoIgnoreCase("otro@gmail.com")).thenReturn(Optional.of(otroCliente));
        when(usuarioRepository.findByCorreoIgnoreCase("vendedor@computienda.cl")).thenReturn(Optional.of(vendedor));
        when(productoRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(notebook));
        when(productoRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(mouse));
        when(boletaRepository.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static Usuario usuario(Long id, String correo, String rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre("Usuario " + id);
        u.setCorreo(correo);
        u.setRol(rol);
        return u;
    }

    private static Producto producto(Long id, String codigo, String nombre, int precio, int stock) {
        Producto p = new Producto();
        p.setId(id);
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setPrecio(precio);
        p.setStock(stock);
        return p;
    }

    private static BoletaRequest compra(String cupon, ItemBoletaRequest... items) {
        return new BoletaRequest(List.of(items), cupon);
    }

    @Test
    void crearDescuentaStockYCalculaTotales() {
        BoletaResponse boleta = boletaService.crear("cliente@gmail.com",
                compra(null, new ItemBoletaRequest(10L, 2), new ItemBoletaRequest(11L, 3)));

        assertEquals(3, notebook.getStock());   // 5 - 2
        assertEquals(7, mouse.getStock());      // 10 - 3
        assertEquals(260000, boleta.subtotal()); // 2*100000 + 3*20000
        assertEquals(0, boleta.descuento());
        assertEquals(260000, boleta.total());
        assertEquals(Boleta.ESTADO_EMITIDA, boleta.estado());
        assertEquals(2, boleta.detalles().size());
        assertEquals("cliente@gmail.com", boleta.clienteCorreo());
        assertNull(boleta.cuponCodigo());
    }

    @Test
    void aplicaCuponDeDescuento() {
        BoletaResponse boleta = boletaService.crear("cliente@gmail.com",
                compra("tech10", new ItemBoletaRequest(10L, 1)));

        assertEquals(100000, boleta.subtotal());
        assertEquals(10000, boleta.descuento());
        assertEquals(90000, boleta.total());
        assertEquals("TECH10", boleta.cuponCodigo());
    }

    @Test
    void cuponInvalidoRechazaLaCompraSinTocarElStock() {
        assertThrows(ReglaNegocioException.class, () -> boletaService.crear("cliente@gmail.com",
                compra("FALSO99", new ItemBoletaRequest(10L, 1))));

        assertEquals(5, notebook.getStock());
        verify(boletaRepository, never()).save(any(Boleta.class));
    }

    @Test
    void stockInsuficienteRechazaLaCompra() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> boletaService.crear(
                "cliente@gmail.com", compra(null, new ItemBoletaRequest(10L, 6))));

        assertTrue(ex.getMessage().contains("Stock insuficiente"));
        verify(boletaRepository, never()).save(any(Boleta.class));
    }

    @Test
    void productoInexistenteLanzaNoEncontrado() {
        when(productoRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> boletaService.crear(
                "cliente@gmail.com", compra(null, new ItemBoletaRequest(99L, 1))));
    }

    @Test
    void lineasRepetidasDelMismoProductoSeUnen() {
        BoletaResponse boleta = boletaService.crear("cliente@gmail.com",
                compra(null, new ItemBoletaRequest(10L, 1), new ItemBoletaRequest(10L, 2)));

        assertEquals(1, boleta.detalles().size());
        assertEquals(3, boleta.detalles().get(0).cantidad());
        assertEquals(2, notebook.getStock());
        assertEquals(300000, boleta.total());
    }

    @Test
    void unaLineaRepetidaQueSuperaElStockTambienSeRechaza() {
        assertThrows(ReglaNegocioException.class, () -> boletaService.crear("cliente@gmail.com",
                compra(null, new ItemBoletaRequest(10L, 3), new ItemBoletaRequest(10L, 3))));
    }

    @Test
    void clienteNoPuedeVerLaBoletaDeOtroPeroSiLaSuya() {
        Boleta boleta = new Boleta();
        boleta.setId(100L);
        boleta.setUsuario(cliente);
        boleta.setFecha(Instant.now());
        boleta.setSubtotal(1000);
        boleta.setDescuento(0);
        boleta.setTotal(1000);
        when(boletaRepository.findById(100L)).thenReturn(Optional.of(boleta));

        assertEquals(100L, boletaService.obtener(100L, "cliente@gmail.com").id());
        assertThrows(AccesoDenegadoException.class, () -> boletaService.obtener(100L, "otro@gmail.com"));
    }

    @Test
    void vendedorPuedeVerCualquierBoleta() {
        Boleta boleta = new Boleta();
        boleta.setId(101L);
        boleta.setUsuario(cliente);
        boleta.setFecha(Instant.now());
        boleta.setSubtotal(1000);
        boleta.setDescuento(0);
        boleta.setTotal(1000);
        when(boletaRepository.findById(101L)).thenReturn(Optional.of(boleta));

        assertEquals(101L, boletaService.obtener(101L, "vendedor@computienda.cl").id());
    }

    @Test
    void anularDevuelveElStockYCambiaElEstado() {
        Boleta boleta = new Boleta();
        boleta.setId(102L);
        boleta.setUsuario(cliente);
        boleta.setFecha(Instant.now());
        boleta.setSubtotal(200000);
        boleta.setDescuento(0);
        boleta.setTotal(200000);
        DetalleBoleta detalle = new DetalleBoleta();
        detalle.setProducto(notebook);
        detalle.setCantidad(2);
        detalle.setPrecioUnitario(100000);
        detalle.setSubtotal(200000);
        boleta.agregarDetalle(detalle);
        notebook.setStock(3); // stock tras la compra original
        when(boletaRepository.findById(102L)).thenReturn(Optional.of(boleta));

        BoletaResponse respuesta = boletaService.anular(102L);

        assertEquals(Boleta.ESTADO_ANULADA, respuesta.estado());
        assertEquals(5, notebook.getStock());
    }

    @Test
    void noSePuedeAnularDosVeces() {
        Boleta boleta = new Boleta();
        boleta.setId(103L);
        boleta.setUsuario(cliente);
        boleta.setEstado(Boleta.ESTADO_ANULADA);
        when(boletaRepository.findById(103L)).thenReturn(Optional.of(boleta));

        assertThrows(ReglaNegocioException.class, () -> boletaService.anular(103L));
    }
}
