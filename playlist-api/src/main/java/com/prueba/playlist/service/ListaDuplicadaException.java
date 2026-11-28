package com.prueba.playlist.service;

public class ListaDuplicadaException extends RuntimeException {

    public ListaDuplicadaException(String nombre) {
        super("Ya existe una lista con el nombre '" + nombre + "'");
    }
}
