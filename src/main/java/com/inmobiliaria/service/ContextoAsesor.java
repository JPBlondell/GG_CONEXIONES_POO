package com.inmobiliaria.service;

import com.inmobiliaria.dao.PersonaDao;
import com.inmobiliaria.dao.PropiedadDao;
import com.inmobiliaria.dominio.Asesor;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.Propiedad;
import java.util.HashMap;
import java.util.Map;

/**
 * Carga en memoria (colecciones del Asesor) sus propiedades y los propietarios relacionados,
 * reutilizando una sola instancia por propiedad para que los cambios se vean en todas partes.
 */
public class ContextoAsesor {

    private final PropiedadDao propiedadDao;
    private final PersonaDao personaDao;

    public ContextoAsesor(PropiedadDao propiedadDao, PersonaDao personaDao) {
        this.propiedadDao = propiedadDao;
        this.personaDao = personaDao;
    }

    public void cargar(Asesor asesor) {
        String id = asesor.getIdAsesor();
        Map<String, Propiedad> porId = new HashMap<>();
        for (Propiedad p : propiedadDao.listarPorAsesor(id)) {
            porId.put(p.getIdPropiedad(), p);
        }
        asesor.getPropiedades().clear();
        asesor.getPropiedades().addAll(porId.values());

        asesor.getPropietarios().clear();
        for (Persona persona : personaDao.listarRelacionadasConAsesor(id)) {
            persona.getInmueblesAsociados().clear();
            for (Propiedad pr : propiedadDao.listarPorPropietario(persona.getIdPersona())) {
                persona.agregarInmueble(porId.getOrDefault(pr.getIdPropiedad(), pr));
            }
            asesor.getPropietarios().add(persona);
        }
    }
}
