package com.inmobiliaria.dao;

import com.inmobiliaria.dominio.Persona;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PersonaDao {

    /** Inserta la persona y su tabla hija; asigna el id. */
    Persona insertar(Persona persona, String idAsesorRegistro);

    void actualizar(Persona persona);

    /** Elimina la persona (las tablas hijas y asociaciones caen en cascada). */
    void eliminar(String idPersona);

    Optional<Persona> buscarPorId(String idPersona);

    Optional<Persona> buscarPorDocIdentidad(String docIdentidad);

    /** Catalogo: busca por documento, nombres, apellidos, RIF o nombre de empresa (maximo 50). */
    List<Persona> buscar(String texto);

    /** Personas registradas por el asesor mas los propietarios de las propiedades que gestiona. */
    List<Persona> listarRelacionadasConAsesor(String idAsesor);

    List<Persona> listarPorPropiedad(String idPropiedad);

    int contarInmuebles(String idPersona);

    boolean existeAsociacion(String idPersona, String idPropiedad);

    /** Suma de los porcentajes de participacion ya asignados a la propiedad. */
    BigDecimal sumarParticipacion(String idPropiedad);

    /** Mapa idPersona -> porcentaje_participacion para una propiedad. */
    default java.util.Map<String, BigDecimal> participacionesPorPropiedad(String idPropiedad) {
        return java.util.Map.of();
    }

    void asociar(String idPersona, String idPropiedad, BigDecimal porcentaje);

    void desasociar(String idPersona, String idPropiedad);
}
