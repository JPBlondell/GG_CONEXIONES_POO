package com.inmobiliaria.service;

import com.inmobiliaria.dominio.Asesor;

/** "Verificar datos del asesor" del UML: todo servicio sensible pide el asesor autenticado por aqui. */
public interface SesionAsesor {

    /** Devuelve el asesor con sesion activa o lanza NegocioException si no hay sesion. */
    Asesor requerirAsesor();
}
