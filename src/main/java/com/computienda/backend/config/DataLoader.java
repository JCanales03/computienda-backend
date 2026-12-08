package com.computienda.backend.config;

import com.computienda.backend.model.Categoria;
import com.computienda.backend.model.Producto;
import com.computienda.backend.model.Rol;
import com.computienda.backend.model.Usuario;
import com.computienda.backend.repository.CategoriaRepository;
import com.computienda.backend.repository.ProductoRepository;
import com.computienda.backend.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Carga datos iniciales al arrancar. Solo inserta lo que NO existe, asi que es seguro
 * ejecutarlo en cada reinicio (no duplica ni pisa datos de Supabase).
 */
@Configuration
public class DataLoader {

    @Bean
    CommandLineRunner cargarDatosIniciales(
            CategoriaRepository categoriaRepository,
            ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.enabled:true}") boolean habilitado,
            @Value("${app.seed.demo-users:true}") boolean usuariosDemo,
            @Value("${app.seed.admin-correo:admin@gmail.com}") String adminCorreo,
            @Value("${app.seed.admin-password:ADMIN12D}") String adminPassword) {

        return args -> {
            if (!habilitado) {
                return;
            }

            // ---------- Categorias ----------
            if (categoriaRepository.count() == 0) {
                categoriaRepository.saveAll(List.of(
                        new Categoria("Notebooks", "Computadores portátiles"),
                        new Categoria("Periféricos", "Mouse, teclados y accesorios"),
                        new Categoria("Monitores", "Pantallas y monitores"),
                        new Categoria("Componentes", "Partes internas del computador"),
                        new Categoria("Procesadores", "CPU Intel y AMD"),
                        new Categoria("Tarjetas de Video", "GPU NVIDIA y AMD"),
                        new Categoria("Placas Madre", "Motherboards"),
                        new Categoria("Memorias RAM", "Módulos de memoria DDR4 y DDR5"),
                        new Categoria("Almacenamiento", "Discos SSD y HDD")));
            }

            // ---------- Productos ----------
            if (productoRepository.count() == 0) {
                Map<String, Categoria> categorias = new HashMap<>();
                for (Categoria c : categoriaRepository.findAll()) {
                    categorias.put(c.getNombre(), c);
                }
                productoRepository.saveAll(List.of(
                        new Producto("PROD-001", "Notebook Gamer Asus TUF F15",
                                "Intel Core i7, 16GB RAM, SSD 512GB, RTX 4060", 949990, 12, 5,
                                "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=600&q=80",
                                categorias.get("Notebooks")),
                        new Producto("PROD-002", "Mouse Gamer Logitech G502 Hero",
                                "Sensor óptico HERO 25K, 11 botones programables, RGB", 49990, 35, 5,
                                "https://images.unsplash.com/photo-1527814050087-3793815479db?auto=format&fit=crop&w=600&q=80",
                                categorias.get("Periféricos")),
                        new Producto("PROD-003", "Teclado Mecánico Redragon Kumara",
                                "Switches Outemu Blue, retroiluminación RGB, formato TKL", 39990, 20, 5,
                                "https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=600&q=80",
                                categorias.get("Periféricos")),
                        new Producto("PROD-004", "Monitor Gamer 24 pulgadas 144Hz",
                                "Panel IPS Full HD, tiempo de respuesta 1ms, FreeSync", 159990, 8, 5,
                                "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=600&q=80",
                                categorias.get("Monitores")),
                        new Producto("PROD-005", "SSD NVMe Kingston 1TB",
                                "Interfaz PCIe 4.0 M.2, lectura hasta 3500 MB/s", 64990, 25, 5,
                                "https://images.unsplash.com/photo-1591799264318-7e6ef8ddb7ea?auto=format&fit=crop&w=600&q=80",
                                categorias.get("Componentes"))));
            }

            // ---------- Usuarios ----------
            // El administrador reemplaza a la cuenta que antes estaba escrita directamente en el JavaScript del frontend.
            crearUsuarioSiNoExiste(usuarioRepository, passwordEncoder, adminCorreo, adminPassword,
                    "Administrador", "Sistema", Rol.ADMINISTRADOR, "11111111K");

            if (usuariosDemo) {
                crearUsuarioSiNoExiste(usuarioRepository, passwordEncoder, "vendedor@computienda.cl", "VENDE123",
                        "Vera", "Vendedora", Rol.VENDEDOR, "22222222K");
                crearUsuarioSiNoExiste(usuarioRepository, passwordEncoder, "cliente@gmail.com", "CLIENTE12",
                        "Carlos", "Cliente", Rol.CLIENTE, "33333333K");
            }
        };
    }

    private void crearUsuarioSiNoExiste(UsuarioRepository repo, PasswordEncoder encoder, String correo,
                                        String password, String nombre, String apellidos, String rol, String run) {
        if (repo.existsByCorreoIgnoreCase(correo)) {
            return;
        }
        Usuario u = new Usuario();
        u.setCorreo(correo.toLowerCase(Locale.ROOT));
        u.setPassword(encoder.encode(password));
        u.setNombre(nombre);
        u.setApellidos(apellidos);
        u.setRol(rol);
        // Si el RUN de demostracion ya lo usa otra cuenta, se deja vacio para no chocar con la restriccion unica
        u.setRun(repo.existsByRun(run) ? null : run);
        u.setRegion("Metropolitana");
        u.setComuna("Santiago");
        repo.save(u);
    }
}
