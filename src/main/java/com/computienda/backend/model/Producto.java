package com.computienda.backend.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// Entidad JPA mapeada a la tabla "productos" en la base de datos
@Entity
@Table(name = "productos")
public class Producto {

    // Clave primaria autoincremental
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Codigo interno unico del producto (ej: PROD-101), usado por el frontend
    @NotBlank(message = "El codigo es obligatorio")
    @Column(nullable = false, unique = true)
    private String codigo;

    // Nombre obligatorio del producto
    @NotBlank(message = "El nombre es obligatorio")
    @Column(nullable = false)
    private String nombre;

    // Descripcion detallada del producto
    @Column(length = 500)
    private String descripcion;

    // Precio unitario en pesos chilenos, no puede ser negativo
    @NotNull(message = "El precio es obligatorio")
    @Min(value = 0, message = "El precio no puede ser negativo")
    @Column(nullable = false)
    private Integer precio;

    // Cantidad disponible en inventario
    @NotNull(message = "El stock es obligatorio")
    @Min(value = 0, message = "El stock no puede ser negativo")
    @Column(nullable = false)
    private Integer stock;

    // Umbral minimo de stock; mapeado como "stock_critico" en JSON para coincidir con el frontend
    @JsonProperty("stock_critico")
    private Integer stockCritico = 5;

    // Ruta o URL de la imagen del producto
    private String imagen;

    // Categoria del producto (coincide con las opciones del formulario admin)
    private String categoria;

    // Constructor vacio requerido por JPA
    public Producto() {
    }

    // Constructor con parametros para facilitar la creacion de instancias
    public Producto(String codigo, String nombre, String descripcion, Integer precio, Integer stock, String imagen, String categoria) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.stock = stock;
        this.imagen = imagen;
        this.categoria = categoria;
    }

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public Integer getPrecio() { return precio; }
    public void setPrecio(Integer precio) { this.precio = precio; }

    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }

    public Integer getStockCritico() { return stockCritico; }
    public void setStockCritico(Integer stockCritico) { this.stockCritico = stockCritico; }

    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
}