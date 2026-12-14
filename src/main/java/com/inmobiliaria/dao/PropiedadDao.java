package com.inmobiliaria.dao;

import com.inmobiliaria.dominio.Propiedad;
import java.util.List;
import java.util.Optional;

public interface PropiedadDao {

    /** Inserta la propiedad y su tabla hija segun el tipo; asigna el id. */
    Propiedad insertar(Propiedad propiedad, String idAsesor);

    /** Devuelve la propiedad con sus documentos obligatorios y opcionales cargados. */
    Optional<Propiedad> buscarPorId(String idPropiedad);

    List<Propiedad> listarPorAsesor(String idAsesor);

    List<Propiedad> listarPorPropietario(String idPersona);

    void actualizar(Propiedad propiedad);

    void actualizarEstado(String idPropiedad, String estado);

    void actualizarEstadoExpediente(String idPropiedad, String estadoExpediente);

    /** Borra solo la fila de la propiedad (hijas y asociaciones en cascada). Los documentos se borran antes. */
    void eliminar(String idPropiedad);
}
