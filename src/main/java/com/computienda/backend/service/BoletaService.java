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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Casos de uso de ordenes de compra (boletas):
 *  - Cliente/Administrador: emitir una compra (descuenta stock, aplica cupon, calcula totales).
 *  - Cliente: ver sus propias compras.
 *  - Administrador/Vendedor: listar y ver el detalle de todas las boletas.
 *  - Administrador: anular una boleta (devuelve el stock).
 */
@Service
@Transactional(readOnly = true)
public class BoletaService {

    private final BoletaRepository boletaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CuponService cuponService;

    public BoletaService(BoletaRepository boletaRepository, ProductoRepository productoRepository,
                         UsuarioRepository usuarioRepository, CuponService cuponService) {
        this.boletaRepository = boletaRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.cuponService = cuponService;
    }

    /**
     * Emite una boleta. Todo ocurre en una sola transaccion: si algun producto no tiene
     * stock suficiente se revierte la compra completa.
     */
    @Transactional
    public BoletaResponse crear(String correoUsuario, BoletaRequest request) {
        Usuario usuario = buscarUsuario(correoUsuario);

        // Valida el cupon primero (si es invalido no se toca el stock)
        int porcentaje = 0;
        String cupon = null;
        if (request.cuponCodigo() != null && !request.cuponCodigo().isBlank()) {
            cupon = request.cuponCodigo().trim().toUpperCase(Locale.ROOT);
            porcentaje = cuponService.validar(cupon);
        }

        // Une lineas repetidas del mismo producto y ordena por id (orden fijo de bloqueo = sin deadlocks)
        Map<Long, Integer> cantidades = new TreeMap<>();
        for (ItemBoletaRequest item : request.items()) {
            cantidades.merge(item.productoId(), item.cantidad(), Integer::sum);
        }

        Boleta boleta = new Boleta();
        boleta.setUsuario(usuario);
        boleta.setFecha(Instant.now());
        boleta.setEstado(Boleta.ESTADO_EMITIDA);

        int subtotal = 0;
        for (Map.Entry<Long, Integer> entrada : cantidades.entrySet()) {
            Long productoId = entrada.getKey();
            int cantidad = entrada.getValue();

            Producto producto = productoRepository.findByIdForUpdate(productoId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("El producto " + productoId + " no existe."));

            if (producto.getStock() < cantidad) {
                throw new ReglaNegocioException("Stock insuficiente para \"" + producto.getNombre()
                        + "\". Disponible: " + producto.getStock() + ".");
            }
            producto.setStock(producto.getStock() - cantidad);

            DetalleBoleta detalle = new DetalleBoleta();
            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(producto.getPrecio());
            detalle.setSubtotal(producto.getPrecio() * cantidad);
            boleta.agregarDetalle(detalle);

            subtotal += detalle.getSubtotal();
        }

        int descuento = cuponService.calcularDescuento(subtotal, porcentaje);

        boleta.setSubtotal(subtotal);
        boleta.setDescuento(descuento);
        boleta.setTotal(subtotal - descuento);
        boleta.setCuponCodigo(cupon);

        return BoletaResponse.desde(boletaRepository.save(boleta));
    }

    /** Todas las boletas (Administrador y Vendedor). */
    public List<BoletaResponse> listar() {
        return boletaRepository.findAllByOrderByFechaDescIdDesc().stream()
                .map(BoletaResponse::desde)
                .toList();
    }

    /** Boletas del usuario autenticado ("Mis compras"). */
    public List<BoletaResponse> listarDeUsuario(String correoUsuario) {
        Usuario usuario = buscarUsuario(correoUsuario);
        return boletaRepository.findByUsuarioIdOrderByFechaDescIdDesc(usuario.getId()).stream()
                .map(BoletaResponse::desde)
                .toList();
    }

    /** Detalle de una boleta. Un Cliente solo puede ver las suyas; el personal ve todas. */
    public BoletaResponse obtener(Long id, String correoSolicitante) {
        Boleta boleta = buscar(id);
        Usuario solicitante = buscarUsuario(correoSolicitante);

        boolean esCliente = Rol.CLIENTE.equals(Rol.normalizar(solicitante.getRol()));
        if (esCliente) {
            boolean esSuya = boleta.getUsuario() != null && boleta.getUsuario().getId().equals(solicitante.getId());
            if (!esSuya) {
                throw new AccesoDenegadoException("No tienes permiso para ver esta boleta.");
            }
        }
        return BoletaResponse.desde(boleta);
    }

    /** Anula la boleta y devuelve el stock de cada producto. */
    @Transactional
    public BoletaResponse anular(Long id) {
        Boleta boleta = buscar(id);
        if (Boleta.ESTADO_ANULADA.equals(boleta.getEstado())) {
            throw new ReglaNegocioException("La boleta ya se encuentra anulada.");
        }

        List<DetalleBoleta> detalles = boleta.getDetalles().stream()
                .sorted(Comparator.comparing((DetalleBoleta d) -> d.getProducto().getId()))
                .toList();
        for (DetalleBoleta detalle : detalles) {
            Long productoId = detalle.getProducto().getId();
            Producto producto = productoRepository.findByIdForUpdate(productoId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("El producto " + productoId + " ya no existe."));
            producto.setStock(producto.getStock() + detalle.getCantidad());
        }

        boleta.setEstado(Boleta.ESTADO_ANULADA);
        return BoletaResponse.desde(boletaRepository.save(boleta));
    }

    private Boleta buscar(Long id) {
        return boletaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Boleta no encontrada."));
    }

    private Usuario buscarUsuario(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado."));
    }
}
