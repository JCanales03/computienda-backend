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
                        "PROD-001",
                        "Procesador AMD Ryzen 7 5800X",
                        "8 nucleos, 16 hilos, frecuencia turbo hasta 4.7 GHz, socket AM4",
                        219990,
                        12,
                        "img/ryzen-7.jpg",
                        "Procesadores"
                    ),
                    new Producto(
                        "PROD-002",
                        "Mouse Gamer Logitech G502 Hero",
                        "Sensor optico HERO 25K, 11 botones programables, RGB",
                        49990,
                        35,
                        "img/mouse-g502.jpg",
                        "Periféricos"
                    ),
                    new Producto(
                        "PROD-003",
                        "Teclado Mecanico Redragon Kumara",
                        "Switches Outemu Blue, retroiluminacion RGB, formato TKL",
                        39990,
                        20,
                        "img/teclado-kumara.jpg",
                        "Periféricos"
                    ),
                    new Producto(
                        "PROD-004",
                        "Tarjeta de Video NVIDIA RTX 4060 8GB",
                        "Arquitectura Ada Lovelace, GDDR6, DLSS 3 y Ray Tracing",
                        349990,
                        8,
                        "img/rtx-4060.jpg",
                        "Tarjetas de Video"
                    ),
                    new Producto(
                        "PROD-005",
                        "SSD NVMe Kingston 1TB",
                        "Interfaz PCIe 4.0 M.2, lectura hasta 3500 MB/s",
                        64990,
                        25,
                        "img/ssd-kingston.jpg",
                        "Almacenamiento"
                    )
                );

                // Inserta todos los productos en la base de datos en una sola operacion
                productoRepository.saveAll(productosIniciales);
            }
        };
    }
}