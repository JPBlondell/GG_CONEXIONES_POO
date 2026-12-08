package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;

/** Propiedad tipo apartamento. */
public class Apartamento extends Propiedad {

    private String tipoApto = "";
    private String piso = "";
    private String nroApto = "";
    private int puestosEstacionamiento = 0;
    private boolean tieneMaletero = false;

    public Apartamento() {
    }

    @Override
    public String getTipoPropiedad() {
        return "APARTAMENTO";
    }

    public String getTipoApto() {
        return tipoApto;
    }

    public void setTipoApto(String tipoApto) {
        this.tipoApto = Texto.limpio(tipoApto);
    }

    public String getPiso() {
        return piso;
    }

    public void setPiso(String piso) {
        this.piso = Texto.limpio(piso);
    }

    public String getNroApto() {
        return nroApto;
    }

    public void setNroApto(String nroApto) {
        this.nroApto = Texto.limpio(nroApto);
    }

    public int getPuestosEstacionamiento() {
        return puestosEstacionamiento;
    }

    public void setPuestosEstacionamiento(int puestosEstacionamiento) {
        this.puestosEstacionamiento = puestosEstacionamiento;
    }

    public boolean isTieneMaletero() {
        return tieneMaletero;
    }

    public void setTieneMaletero(boolean tieneMaletero) {
        this.tieneMaletero = tieneMaletero;
    }
}
