package com.prueba.playlist.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Canción de una lista. Sin referencia de vuelta a la lista (DECISIONES.md §4). */
@Entity
public class Cancion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 200)
    private String titulo;

    @Column(length = 200)
    private String artista;

    @Column(length = 200)
    private String album;

    @Column(length = 10)
    private String anno;

    @Column(length = 200)
    private String genero;

    protected Cancion() {
        // requerido por JPA
    }

    public Cancion(String titulo, String artista, String album, String anno, String genero) {
        this.titulo = titulo;
        this.artista = artista;
        this.album = album;
        this.anno = anno;
        this.genero = genero;
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getArtista() {
        return artista;
    }

    public String getAlbum() {
        return album;
    }

    public String getAnno() {
        return anno;
    }

    public String getGenero() {
        return genero;
    }
}
