package com.inmobiliaria.service;

import com.inmobiliaria.dao.PropiedadDao;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.dominio.DocumentoPdf;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.PersonaJuridica;
import com.inmobiliaria.dominio.PersonaNatural;
import com.inmobiliaria.dominio.Propiedad;
import java.util.ArrayList;
import java.util.List;

/**
 * Evalua el expediente de una propiedad con las reglas del dominio y registra el resultado
 * (COMPLETO / PENDIENTE). Debe invocarse dentro de la transaccion del servicio que lo usa.
 */
public class ExpedienteEvaluador {

    private final PropiedadDao propiedadDao;

    public ExpedienteEvaluador(PropiedadDao propiedadDao) {
        this.propiedadDao = propiedadDao;
    }

    /** Recalcula y, si cambio, guarda el estado del expediente. Devuelve el estado vigente. */
    public String sincronizar(Asesor asesor, Propiedad propiedad) {
        String nuevo = asesor.validarExpedienteCompleto(propiedad)
                ? Propiedad.EXPEDIENTE_COMPLETO : Propiedad.EXPEDIENTE_PENDIENTE;
        if (!nuevo.equals(propiedad.getEstadoExpediente())) {
            propiedadDao.actualizarEstadoExpediente(propiedad.getIdPropiedad(), nuevo);
            propiedad.setEstadoExpediente(nuevo);
        }
        return nuevo;
    }

    /** Lista legible de lo que impide que el expediente este completo. */
    public List<String> pendientes(Asesor asesor, Propiedad p) {
        List<String> faltas = new ArrayList<>();
        revisar(faltas, "Documento de propiedad", p.getDocPropiedad());
        revisar(faltas, "Ficha catastral", p.getFichaCatastral());
        revisar(faltas, "Impuesto municipal", p.getImpuestoMunicipal());
        int propietarios = 0;
        for (Persona persona : asesor.getPropietarios()) {
            if (!persona.getInmueblesAsociados().contains(p)) {
                continue;
            }
            propietarios++;
            if (persona instanceof PersonaJuridica j) {
                revisar(faltas, "Acta conjuntiva de " + j.getNombreEmpresa(), j.getActaConjuntiva());
                revisar(faltas, "Acta de asambleas de " + j.getNombreEmpresa(), j.getActaAsambleas());
            }
            if (!persona.verificarDocumentosCompletos() && !(persona instanceof PersonaJuridica)) {
                faltas.add("Datos de identidad incompletos de " + persona.getNombreCompleto());
            }
        }
        if (propietarios == 0) {
            faltas.add("La propiedad no tiene propietarios asociados");
        }
        return faltas;
    }

    private static void revisar(List<String> faltas, String etiqueta, DocumentoPdf d) {
        if (!d.tieneArchivo()) {
            faltas.add(etiqueta + ": no se ha cargado");
        } else if (d.estaVencido()) {
            faltas.add(etiqueta + ": vencido (" + d.getFechaVencimiento() + ")");
        } else if (!d.estaProcesado()) {
            faltas.add(etiqueta + ": " + d.getEstado().toLowerCase().replace('_', ' '));
        }
    }
}
