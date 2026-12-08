package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;

/** Propiedad tipo terreno. */
public class Terreno extends Propiedad {

    private String varUrbanaTerreno = "";
    private String topografia = "";

    public Terreno() {
    }

    @Override
    public String getTipoPropiedad() {
        return "TERRENO";
    }

    public String getVarUrbanaTerreno() {
        return varUrbanaTerreno;
    }

    public void setVarUrbanaTerreno(String varUrbanaTerreno) {
        this.varUrbanaTerreno = Texto.limpio(varUrbanaTerreno);
    }

    public String getTopografia() {
        return topografia;
    }

    public void setTopografia(String topografia) {
        this.topografia = Texto.limpio(topografia);
    }
}
