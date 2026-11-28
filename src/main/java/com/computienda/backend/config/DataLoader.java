package com.computienda.backend.config;

import com.computienda.backend.model.Producto;
import com.computienda.backend.repository.ProductoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

// Clase de configuracion que precarga productos iniciales al arrancar la aplicacion
@Configuration
public class DataLoader {

    // Bean ejecutado automaticamente por Spring Boot al finalizar el inicio del servidor
    @Bean
    CommandLineRunner cargarDatosIniciales(ProductoRepository productoRepository) {
        return args -> {
            // Verifica si la tabla esta vacia para evitar duplicar registros en cada reinicio
            if (productoRepository.count() == 0) {
                List<Producto> productosIniciales = List.of(
                    new Producto(
                        "Notebook Gamer Asus TUF F15",
                        "Intel Core i7, 16GB RAM, SSD 512GB, RTX 4060",
                        949990,
                        12,
                        "img/notebook-asus.jpg",
                        "Notebooks"
                    ),
                    new Producto(
                        "Mouse Gamer Logitech G502 Hero",
                        "Sensor optico HERO 25K, 11 botones programables, RGB",
                        49990,
                        35,
                        "img/mouse-g502.jpg",
                        "Perifericos"
                    ),
                    new Producto(
                        "Teclado Mecanico Redragon Kumara",
                        "Switches Outemu Blue, retroiluminacion RGB, formato TKL",
                        39990,
                        20,
                        "img/teclado-kumara.jpg",
                        "Perifericos"
                    ),
                    new Producto(
                        "Monitor Gamer 24 pulgadas 144Hz",
                        "Panel IPS Full HD, tiempo de respuesta 1ms, FreeSync",
                        159990,
                        8,
                        "img/monitor-144hz.jpg",
                        "Monitores"
                    ),
                    new Producto(
                        "SSD NVMe Kingston 1TB",
                        "Interfaz PCIe 4.0 M.2, lectura hasta 3500 MB/s",
                        64990,
                        25,
                        "img/ssd-kingston.jpg",
                        "Componentes"
                    )
                );

                // Inserta todos los productos en la base de datos en una sola operacion
                productoRepository.saveAll(productosIniciales);
            }
        };
    }
}