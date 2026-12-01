package com.example.demo.pruebas;

import java.util.List;

public class RegistroSql {
    private static final ThreadLocal<List<String>> CONSULTAS = new ThreadLocal<>();

    public static void iniciar(List<String> consultas) {
        CONSULTAS.set(consultas);
    }

    public static void terminar() {
        CONSULTAS.remove();
    }

    static String registrar(String sql) {
        var consultas = CONSULTAS.get();
        if (consultas != null) consultas.add(sql);
        return sql;
    }
}
