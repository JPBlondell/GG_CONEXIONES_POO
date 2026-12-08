package com.inmobiliaria.service;

/**
 * Un documento auditable del expediente.
 * ambito: PROPIEDAD o PERSONA; idEntidad: id de la propiedad o de la persona juridica;
 * clave: categoria (DOC_PROPIEDAD, ACTA_CONJUNTIVA...) o id del DocOpcional.
 */
public record ItemExpediente(
        String ambito,
        String idEntidad,
        String clave,
        String etiqueta,
        String estado,
        boolean cargado,
        boolean vencido) {

    public static final String AMBITO_PROPIEDAD = "PROPIEDAD";
    public static final String AMBITO_PERSONA = "PERSONA";
}
