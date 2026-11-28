package com.prueba.playlist.service;

public class ListaNoEncontradaException extends RuntimeException {

    public ListaNoEncontradaException(String nombre) {
        super("No existe la lista '" + nombre + "'");
    }
}
