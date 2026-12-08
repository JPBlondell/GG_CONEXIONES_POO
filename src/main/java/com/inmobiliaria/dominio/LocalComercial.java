package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;

/** Propiedad tipo local comercial. */
public class LocalComercial extends Propiedad {

    private String ubicacionLocal = "";

    public LocalComercial() {
    }

    @Override
    public String getTipoPropiedad() {
        return "LOCAL_COMERCIAL";
    }

    public String getUbicacionLocal() {
        return ubicacionLocal;
    }

    public void setUbicacionLocal(String ubicacionLocal) {
        this.ubicacionLocal = Texto.limpio(ubicacionLocal);
    }
}
