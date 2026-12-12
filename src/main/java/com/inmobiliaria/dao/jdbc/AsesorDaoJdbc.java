package com.inmobiliaria.dao.jdbc;

import com.inmobiliaria.dao.AsesorDao;
import com.inmobiliaria.dominio.Asesor;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class AsesorDaoJdbc implements AsesorDao {

    private static final String SELECT = "SELECT id_asesor, nombres, apellidos, correo, contrasena_hash, "
            + "nro_telefono FROM asesor WHERE activo = TRUE AND ";

    private final ConexionJdbc db;

    public AsesorDaoJdbc(ConexionJdbc db) {
        this.db = db;
    }

    @Override
    public Asesor insertar(Asesor a) {
        return db.usar(c -> {
            long id = JdbcUtil.insertar(c,
                    "INSERT INTO asesor (nombres, apellidos, correo, contrasena_hash, nro_telefono) "
                            + "VALUES (?, ?, ?, ?, ?) RETURNING id_asesor",
                    a.getNombres(), a.getApellidos(), a.getCorreo(), a.getContrasena(),
                    JdbcUtil.nullSiVacio(a.getNroTelefono()));
            a.setIdAsesor(String.valueOf(id));
            return a;
        });
    }

    @Override
    public Optional<Asesor> buscarPorCorreo(String correo) {
        return db.usar(c -> JdbcUtil.consultarUno(c, SELECT + "LOWER(correo) = LOWER(?)", AsesorDaoJdbc::mapear, correo));
    }

    @Override
    public Optional<Asesor> buscarPorId(String idAsesor) {
        return db.usar(c -> JdbcUtil.consultarUno(c, SELECT + "id_asesor = ?", AsesorDaoJdbc::mapear,
                JdbcUtil.id(idAsesor)));
    }

    @Override
    public void actualizarContrasena(String idAsesor, String hash) {
        db.usar(c -> JdbcUtil.ejecutar(c, "UPDATE asesor SET contrasena_hash = ? WHERE id_asesor = ?",
                hash, JdbcUtil.id(idAsesor)));
    }

    private static Asesor mapear(ResultSet rs) throws SQLException {
        Asesor a = new Asesor();
        a.setIdAsesor(rs.getString("id_asesor"));
        a.setNombres(JdbcUtil.texto(rs, "nombres"));
        a.setApellidos(JdbcUtil.texto(rs, "apellidos"));
        a.setCorreo(JdbcUtil.texto(rs, "correo"));
        a.setContrasena(JdbcUtil.texto(rs, "contrasena_hash"));
        a.setNroTelefono(JdbcUtil.texto(rs, "nro_telefono"));
        return a;
    }
}
