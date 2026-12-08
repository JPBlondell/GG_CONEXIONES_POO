package com.inmobiliaria.dominio;

import com.inmobiliaria.util.Texto;

/** Propiedad tipo oficina. */
public class Oficina extends Propiedad {

    private String tipoEdificacion = "";
    private int puestosEstacionamiento = 0;
    private boolean controlDeAcesso = false;

    public Oficina() {
    }

    @Override
    public String getTipoPropiedad() {
        return "OFICINA";
    }

    public String getTipoEdificacion() {
        return tipoEdificacion;
    }

    public void setTipoEdificacion(String tipoEdificacion) {
        this.tipoEdificacion = Texto.limpio(tipoEdificacion);
    }

    public int getPuestosEstacionamiento() {
        return puestosEstacionamiento;
    }

    public void setPuestosEstacionamiento(int puestosEstacionamiento) {
        this.puestosEstacionamiento = puestosEstacionamiento;
    }

    /** Nombre tal como aparece en el UML (controlDeAcesso). */
    public boolean isControlDeAcesso() {
        return controlDeAcesso;
    }

    public void setControlDeAcesso(boolean controlDeAcesso) {
        this.controlDeAcesso = controlDeAcesso;
    }
}
