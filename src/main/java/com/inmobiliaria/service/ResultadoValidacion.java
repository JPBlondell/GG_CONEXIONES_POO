package com.inmobiliaria.service;

import java.util.List;

/** Resultado de validar un expediente: estado registrado y motivos pendientes. */
public record ResultadoValidacion(String estado, boolean completo, List<String> pendientes) {
}
