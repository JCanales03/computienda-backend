package com.computienda.backend.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba la API completa (controladores + Spring Security + JWT + servicios + BD H2)
 * verificando que cada rol solo accede a lo que le corresponde.
 */
@SpringBootTest
@ActiveProfiles("test")
class SeguridadApiIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    // ---------------------------------------------------------------- utilidades

    private String login(String correo, String password) throws Exception {
        String cuerpo = "{\"correo\":\"" + correo + "\",\"password\":\"" + password + "\"}";
        MvcResult resultado = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.token");
    }

    private String tokenAdmin() throws Exception {
        return login("admin@gmail.com", "ADMIN12D");
    }

    private String tokenVendedor() throws Exception {
        return login("vendedor@computienda.cl", "VENDE123");
    }

    private String tokenCliente() throws Exception {
        return login("cliente@gmail.com", "CLIENTE12");
    }

    private long primerIdDe(String ruta) throws Exception {
        String json = mockMvc.perform(get(ruta)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(json, "$[0].id");
        return id.longValue();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    // ---------------------------------------------------------------- publico / autenticacion

    @Test
    void catalogoYCategoriasSonPublicos() throws Exception {
        mockMvc.perform(get("/api/v1/productos")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").exists())
                .andExpect(jsonPath("$[0].categoria").exists());
        mockMvc.perform(get("/api/v1/categorias")).andExpect(status().isOk());
    }

    @Test
    void swaggerDocumentaLaApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/productos']").exists());
    }

    @Test
    void loginConCredencialesIncorrectasDevuelve401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin@gmail.com\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales incorrectas."));
    }

    @Test
    void loginConDatosInvalidosDevuelve400ConDetalleDeCampos() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").exists());
    }

    @Test
    void tokenInvalidoDevuelve401() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer esto.no.es.un.jwt"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginDevuelveElRolYPerfilCoincide() throws Exception {
        String token = tokenVendedor();
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("Vendedor"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void registroPublicoCreaClienteYPermiteIniciarSesion() throws Exception {
        String correo = "nuevo" + System.nanoTime() + "@gmail.com";
        String cuerpo = "{\"nombre\":\"Nuevo Cliente\",\"correo\":\"" + correo + "\",\"password\":\"abcd\"}";

        mockMvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("Cliente"));

        login(correo, "abcd");

        // Mismo correo otra vez -> 409
        mockMvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isConflict());
    }

    @Test
    void registroNoPermiteElegirRolNiDominiosNoPermitidos() throws Exception {
        String conRolAdmin = "{\"nombre\":\"Hacker\",\"correo\":\"hacker" + System.nanoTime()
                + "@gmail.com\",\"password\":\"abcd\",\"rol\":\"Administrador\"}";
        MvcResult intento = mockMvc.perform(post("/api/v1/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON).content(conRolAdmin))
                .andReturn();
        int estado = intento.getResponse().getStatus();
        if (estado == 201) {
            // el campo "rol" del cuerpo se ignora: la cuenta queda como Cliente
            assertEquals("Cliente", JsonPath.read(intento.getResponse().getContentAsString(), "$.rol"));
        } else {
            assertEquals(400, estado); // o bien se rechaza por propiedad desconocida: igualmente seguro
        }

        mockMvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X\",\"correo\":\"x@otrodominio.com\",\"password\":\"abcd\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------- autorizacion por rol

    private String productoNuevoJson(long categoriaId) {
        return "{\"codigo\":\"T-" + System.nanoTime() + "\",\"nombre\":\"Producto de prueba\",\"descripcion\":\"d\","
                + "\"precio\":1000,\"stock\":10,\"stockCritico\":2,\"categoriaId\":" + categoriaId + "}";
    }

    @Test
    void crearProductoSinTokenDevuelve401() throws Exception {
        long categoriaId = primerIdDe("/api/v1/categorias");
        mockMvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON)
                        .content(productoNuevoJson(categoriaId)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clienteYVendedorNoPuedenCrearProductos() throws Exception {
        long categoriaId = primerIdDe("/api/v1/categorias");
        mockMvc.perform(post("/api/v1/productos").header("Authorization", bearer(tokenCliente()))
                        .contentType(MediaType.APPLICATION_JSON).content(productoNuevoJson(categoriaId)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/productos").header("Authorization", bearer(tokenVendedor()))
                        .contentType(MediaType.APPLICATION_JSON).content(productoNuevoJson(categoriaId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void administradorPuedeCrearProductoYElCodigoDuplicadoDa409() throws Exception {
        long categoriaId = primerIdDe("/api/v1/categorias");
        String cuerpo = productoNuevoJson(categoriaId);
        String token = tokenAdmin();

        mockMvc.perform(post("/api/v1/productos").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists());

        mockMvc.perform(post("/api/v1/productos").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isConflict());
    }

    @Test
    void productoConPrecioNegativoDevuelve400() throws Exception {
        long categoriaId = primerIdDe("/api/v1/categorias");
        String cuerpo = "{\"codigo\":\"NEG-1\",\"nombre\":\"Malo\",\"precio\":-5,\"stock\":1,\"categoriaId\":" + categoriaId + "}";
        mockMvc.perform(post("/api/v1/productos").header("Authorization", bearer(tokenAdmin()))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.precio").exists());
    }

    @Test
    void soloElAdministradorAccedeALosUsuarios() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/usuarios").header("Authorization", bearer(tokenCliente())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/usuarios").header("Authorization", bearer(tokenVendedor())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/usuarios").header("Authorization", bearer(tokenAdmin())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void elVendedorVeLasOrdenesPeroElClienteNo() throws Exception {
        mockMvc.perform(get("/api/v1/boletas").header("Authorization", bearer(tokenVendedor())))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/boletas").header("Authorization", bearer(tokenAdmin())))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/boletas").header("Authorization", bearer(tokenCliente())))
                .andExpect(status().isForbidden());
    }

    @Test
    void elVendedorNoPuedeComprar() throws Exception {
        long productoId = primerIdDe("/api/v1/productos");
        String cuerpo = "{\"items\":[{\"productoId\":" + productoId + ",\"cantidad\":1}]}";
        mockMvc.perform(post("/api/v1/boletas").header("Authorization", bearer(tokenVendedor()))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- flujo completo de compra

    @Test
    void flujoDeCompraDescuentaStockYRespetaPermisosSobreLaBoleta() throws Exception {
        // 1) producto de partida
        String listado = mockMvc.perform(get("/api/v1/productos")).andReturn().getResponse().getContentAsString();
        Number idNumero = JsonPath.read(listado, "$[0].id");
        long productoId = idNumero.longValue();
        int stockAntes = ((Number) JsonPath.read(listado, "$[0].stock")).intValue();
        int precio = ((Number) JsonPath.read(listado, "$[0].precio")).intValue();

        // 2) el cliente compra 2 unidades con cupon TECH10
        String cuerpo = "{\"items\":[{\"productoId\":" + productoId + ",\"cantidad\":2}],\"cuponCodigo\":\"TECH10\"}";
        MvcResult compra = mockMvc.perform(post("/api/v1/boletas").header("Authorization", bearer(tokenCliente()))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("EMITIDA"))
                .andExpect(jsonPath("$.cuponCodigo").value("TECH10"))
                .andReturn();
        String boletaJson = compra.getResponse().getContentAsString();
        long boletaId = ((Number) JsonPath.read(boletaJson, "$.id")).longValue();
        int subtotal = precio * 2;
        int descuento = (int) Math.round(subtotal * 10 / 100.0);
        assertEquals(subtotal - descuento, ((Number) JsonPath.read(boletaJson, "$.total")).intValue());

        // 3) el stock bajo en 2
        mockMvc.perform(get("/api/v1/productos/" + productoId))
                .andExpect(jsonPath("$.stock").value(stockAntes - 2));

        // 4) permisos sobre la boleta: dueno, vendedor y admin pueden verla; otro cliente no
        mockMvc.perform(get("/api/v1/boletas/" + boletaId).header("Authorization", bearer(tokenCliente())))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/boletas/" + boletaId).header("Authorization", bearer(tokenVendedor())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detalles[0].cantidad").value(2));

        String otroCorreo = "otro" + System.nanoTime() + "@gmail.com";
        mockMvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Otro\",\"correo\":\"" + otroCorreo + "\",\"password\":\"abcd\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/v1/boletas/" + boletaId).header("Authorization", bearer(login(otroCorreo, "abcd"))))
                .andExpect(status().isForbidden());

        // 5) "mis compras" del cliente incluye la boleta
        mockMvc.perform(get("/api/v1/boletas/mis-compras").header("Authorization", bearer(tokenCliente())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists());

        // 6) solo el administrador anula (el vendedor recibe 403) y el stock se restituye
        mockMvc.perform(put("/api/v1/boletas/" + boletaId + "/anular").header("Authorization", bearer(tokenVendedor())))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/boletas/" + boletaId + "/anular").header("Authorization", bearer(tokenAdmin())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"));
        mockMvc.perform(get("/api/v1/productos/" + productoId))
                .andExpect(jsonPath("$.stock").value(stockAntes));
    }

    @Test
    void comprarMasDelStockDisponibleDevuelve400() throws Exception {
        long productoId = primerIdDe("/api/v1/productos");
        String cuerpo = "{\"items\":[{\"productoId\":" + productoId + ",\"cantidad\":100000}]}";
        String respuesta = mockMvc.perform(post("/api/v1/boletas").header("Authorization", bearer(tokenCliente()))
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertTrue(respuesta.contains("Stock insuficiente"));
    }

    @Test
    void cuponesSePuedenConsultarSinSesion() throws Exception {
        mockMvc.perform(get("/api/v1/cupones/compu20")).andExpect(status().isOk())
                .andExpect(jsonPath("$.porcentaje").value(20));
        mockMvc.perform(get("/api/v1/cupones/NOEXISTE")).andExpect(status().isNotFound());
    }

    @Test
    void contactoSeEnviaSinSesionPeroSoloElAdminLoLee() throws Exception {
        String cuerpo = "{\"nombre\":\"Visita\",\"correo\":\"visita@gmail.com\",\"mensaje\":\"Hola, consulta por un notebook\"}";
        mockMvc.perform(post("/api/v1/contactos").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/v1/contactos")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/contactos").header("Authorization", bearer(tokenVendedor())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/contactos").header("Authorization", bearer(tokenAdmin())))
                .andExpect(status().isOk());
    }
}
