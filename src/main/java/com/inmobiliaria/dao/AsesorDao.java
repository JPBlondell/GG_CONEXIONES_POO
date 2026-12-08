package com.inmobiliaria.dao;

import com.inmobiliaria.dominio.Asesor;
import java.util.Optional;

public interface AsesorDao {

    /** Inserta y asigna el id. {@code getContrasena()} ya debe contener el hash. */
    Asesor insertar(Asesor asesor);

    Optional<Asesor> buscarPorCorreo(String correo);

    Optional<Asesor> buscarPorId(String idAsesor);

    void actualizarContrasena(String idAsesor, String hash);
}
