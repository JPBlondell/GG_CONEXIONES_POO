package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;

/** Propietario persona natural. */
public class PersonaNatural extends Persona {

    public static final String TIPO = "NATURAL";

    private String nombres = "";
    private String apellidos = "";
    private String rif = "";

    public PersonaNatural() {
    }

    @Override
    public String getTipoPersona() {
        return TIPO;
    }

    @Override
    public String getNombreCompleto() {
        return (nombres + " " + apellidos).trim();
    }

    /** La persona natural no tiene PDFs en el UML: se exigen sus datos de identidad completos. */
    @Override
    public boolean verificarDocumentosCompletos() {
        return super.verificarDocumentosCompletos()
                && !nombres.isBlank() && !apellidos.isBlank() && !rif.isBlank();
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = Texto.limpio(nombres);
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = Texto.limpio(apellidos);
    }

    public String getRif() {
        return rif;
    }

    public void setRif(String rif) {
        this.rif = Texto.limpio(rif);
    }
}
