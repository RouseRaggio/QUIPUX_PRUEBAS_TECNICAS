package com.prueba.playlist.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;

/** Lista de reproducción. El nombre es único (restricción uk_lista_nombre, DECISIONES.md §4). */
@Entity
@Table(name = "lista_reproduccion",
        uniqueConstraints = @UniqueConstraint(name = ListaReproduccion.UK_NOMBRE, columnNames = "nombre"))
public class ListaReproduccion {

    public static final String UK_NOMBRE = "uk_lista_nombre";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "lista_id", nullable = false)
    @OrderColumn(name = "posicion")
    private List<Cancion> canciones = new ArrayList<>();

    protected ListaReproduccion() {
        // requerido por JPA
    }

    public ListaReproduccion(String nombre, String descripcion, List<Cancion> canciones) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.canciones = new ArrayList<>(canciones);
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public List<Cancion> getCanciones() {
        return canciones;
    }
}
