package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;

/** Propiedad tipo casa. */
public class Casa extends Propiedad {

    private boolean urbanizacionCerrada = false;
    private String tipoDeCasa = "";

    public Casa() {
    }

    @Override
    public String getTipoPropiedad() {
        return "CASA";
    }

    public boolean isUrbanizacionCerrada() {
        return urbanizacionCerrada;
    }

    public void setUrbanizacionCerrada(boolean urbanizacionCerrada) {
        this.urbanizacionCerrada = urbanizacionCerrada;
    }

    public String getTipoDeCasa() {
        return tipoDeCasa;
    }

    public void setTipoDeCasa(String tipoDeCasa) {
        this.tipoDeCasa = Texto.limpio(tipoDeCasa);
    }
}
