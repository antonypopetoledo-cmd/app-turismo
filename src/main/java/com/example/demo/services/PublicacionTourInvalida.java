package com.example.demo.services;

import org.springframework.http.HttpStatus;

public class PublicacionTourInvalida extends RuntimeException {
    private final String campo;
    private final HttpStatus estado;

    public PublicacionTourInvalida(String campo, String mensaje) {
        this(campo, mensaje, HttpStatus.BAD_REQUEST);
    }

    public PublicacionTourInvalida(String campo, String mensaje, HttpStatus estado) {
        super(mensaje);
        this.campo = campo;
        this.estado = estado;
    }

    public String getCampo() { return campo; }

    public HttpStatus getEstado() { return estado; }
}
