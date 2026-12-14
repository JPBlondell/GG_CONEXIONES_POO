package com.inmobiliaria.dao.jdbc;

import com.inmobiliaria.dao.DocumentoDao;
import com.inmobiliaria.dao.PropiedadDao;
import com.inmobiliaria.dominio.Apartamento;
import com.inmobiliaria.dominio.Casa;
import com.inmobiliaria.dominio.DocumentoPdf;
import com.inmobiliaria.dominio.LocalComercial;
import com.inmobiliaria.dominio.Oficina;
import com.inmobiliaria.dominio.Propiedad;
import com.inmobiliaria.dominio.PropiedadFactory;
import com.inmobiliaria.dominio.Terreno;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class PropiedadDaoJdbc implements PropiedadDao {

    private static final String SELECT = "SELECT p.id_propiedad, p.tipo_propiedad, p.tipo_operacion, p.mts2, "
            + "p.precio, p.direccion, p.descripcion, p.estado, p.estado_expediente, "
            + "c.urbanizacion_cerrada, c.tipo_de_casa, "
            + "a.tipo_apto, a.piso, a.nro_apto, a.puestos_estacionamiento AS apto_puestos, a.tiene_maletero, "
            + "o.tipo_edificacion, o.puestos_estacionamiento AS ofi_puestos, o.control_de_acceso, "
            + "t.var_urbana_terreno, t.topografia, l.ubicacion_local "
            + "FROM propiedad p "
            + "LEFT JOIN casa c ON c.id_propiedad = p.id_propiedad "
            + "LEFT JOIN apartamento a ON a.id_propiedad = p.id_propiedad "
            + "LEFT JOIN oficina o ON o.id_propiedad = p.id_propiedad "
            + "LEFT JOIN terreno t ON t.id_propiedad = p.id_propiedad "
            + "LEFT JOIN local_comercial l ON l.id_propiedad = p.id_propiedad ";

    private final ConexionJdbc db;
    private final DocumentoDao documentoDao;

    public PropiedadDaoJdbc(ConexionJdbc db, DocumentoDao documentoDao) {
        this.db = db;
        this.documentoDao = documentoDao;
    }

    @Override
    public Propiedad insertar(Propiedad p, String idAsesor) {
        return db.usar(c -> {
            long id = JdbcUtil.insertar(c,
                    "INSERT INTO propiedad (tipo_propiedad, tipo_operacion, mts2, precio, direccion, descripcion, "
                            + "estado, estado_expediente, id_asesor) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
                            + "RETURNING id_propiedad",
                    p.getTipoPropiedad(), p.getTipoOperacion(), new BigDecimal(p.getMts2()),
                    BigDecimal.valueOf(p.getPrecio()), p.getDireccion(), JdbcUtil.nullSiVacio(p.getDescripcion()),
                    p.getEstado(), p.getEstadoExpediente(), JdbcUtil.id(idAsesor));
            insertarSubtipo(c, id, p);
            p.setIdPropiedad(String.valueOf(id));
            return p;
        });
    }

    @Override
    public void actualizar(Propiedad p) {
        long id = JdbcUtil.id(p.getIdPropiedad());
        db.usar(c -> {
            String tipoAnterior = JdbcUtil.consultarUno(c,
                    "SELECT tipo_propiedad FROM propiedad WHERE id_propiedad = ?",
                    rs -> JdbcUtil.texto(rs, "tipo_propiedad"), id)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No existe la propiedad " + p.getIdPropiedad() + " en la base de datos."));

            JdbcUtil.ejecutar(c,
                    "UPDATE propiedad SET tipo_propiedad = ?, tipo_operacion = ?, mts2 = ?, precio = ?, "
                            + "direccion = ?, descripcion = ?, estado = ? WHERE id_propiedad = ?",
                    p.getTipoPropiedad(), p.getTipoOperacion(), new BigDecimal(p.getMts2()),
                    BigDecimal.valueOf(p.getPrecio()), p.getDireccion(), JdbcUtil.nullSiVacio(p.getDescripcion()),
                    p.getEstado(), id);

            if (tipoAnterior.equals(p.getTipoPropiedad())) {
                actualizarSubtipo(c, id, p);
            } else {
                eliminarSubtipo(c, id, tipoAnterior);
                insertarSubtipo(c, id, p);
            }
            return null;
        });
    }

    private static void insertarSubtipo(java.sql.Connection c, long id, Propiedad p) throws SQLException {
        if (p instanceof Casa x) {
            JdbcUtil.ejecutar(c, "INSERT INTO casa (id_propiedad, urbanizacion_cerrada, tipo_de_casa) "
                    + "VALUES (?, ?, ?)", id, x.isUrbanizacionCerrada(), x.getTipoDeCasa());
        } else if (p instanceof Apartamento x) {
            JdbcUtil.ejecutar(c, "INSERT INTO apartamento (id_propiedad, tipo_apto, piso, nro_apto, "
                    + "puestos_estacionamiento, tiene_maletero) VALUES (?, ?, ?, ?, ?, ?)",
                    id, x.getTipoApto(), x.getPiso(), x.getNroApto(), x.getPuestosEstacionamiento(),
                    x.isTieneMaletero());
        } else if (p instanceof Oficina x) {
            JdbcUtil.ejecutar(c, "INSERT INTO oficina (id_propiedad, tipo_edificacion, "
                    + "puestos_estacionamiento, control_de_acceso) VALUES (?, ?, ?, ?)",
                    id, x.getTipoEdificacion(), x.getPuestosEstacionamiento(), x.isControlDeAcesso());
        } else if (p instanceof Terreno x) {
            JdbcUtil.ejecutar(c, "INSERT INTO terreno (id_propiedad, var_urbana_terreno, topografia) "
                    + "VALUES (?, ?, ?)", id, x.getVarUrbanaTerreno(), x.getTopografia());
        } else if (p instanceof LocalComercial x) {
            JdbcUtil.ejecutar(c, "INSERT INTO local_comercial (id_propiedad, ubicacion_local) VALUES (?, ?)",
                    id, x.getUbicacionLocal());
        } else {
            throw new IllegalArgumentException("Tipo de propiedad no soportado: " + p.getClass());
        }
    }

    private static void actualizarSubtipo(java.sql.Connection c, long id, Propiedad p) throws SQLException {
        if (p instanceof Casa x) {
            JdbcUtil.ejecutar(c, "UPDATE casa SET urbanizacion_cerrada = ?, tipo_de_casa = ? WHERE id_propiedad = ?",
                    x.isUrbanizacionCerrada(), x.getTipoDeCasa(), id);
        } else if (p instanceof Apartamento x) {
            JdbcUtil.ejecutar(c, "UPDATE apartamento SET tipo_apto = ?, piso = ?, nro_apto = ?, "
                    + "puestos_estacionamiento = ?, tiene_maletero = ? WHERE id_propiedad = ?",
                    x.getTipoApto(), x.getPiso(), x.getNroApto(), x.getPuestosEstacionamiento(),
                    x.isTieneMaletero(), id);
        } else if (p instanceof Oficina x) {
            JdbcUtil.ejecutar(c, "UPDATE oficina SET tipo_edificacion = ?, puestos_estacionamiento = ?, "
                    + "control_de_acceso = ? WHERE id_propiedad = ?",
                    x.getTipoEdificacion(), x.getPuestosEstacionamiento(), x.isControlDeAcesso(), id);
        } else if (p instanceof Terreno x) {
            JdbcUtil.ejecutar(c, "UPDATE terreno SET var_urbana_terreno = ?, topografia = ? WHERE id_propiedad = ?",
                    x.getVarUrbanaTerreno(), x.getTopografia(), id);
        } else if (p instanceof LocalComercial x) {
            JdbcUtil.ejecutar(c, "UPDATE local_comercial SET ubicacion_local = ? WHERE id_propiedad = ?",
                    x.getUbicacionLocal(), id);
        } else {
            throw new IllegalArgumentException("Tipo de propiedad no soportado: " + p.getClass());
        }
    }

    private static void eliminarSubtipo(java.sql.Connection c, long id, String tipoAnterior) throws SQLException {
        switch (tipoAnterior) {
            case "CASA" -> JdbcUtil.ejecutar(c, "DELETE FROM casa WHERE id_propiedad = ?", id);
            case "APARTAMENTO" -> JdbcUtil.ejecutar(c, "DELETE FROM apartamento WHERE id_propiedad = ?", id);
            case "OFICINA" -> JdbcUtil.ejecutar(c, "DELETE FROM oficina WHERE id_propiedad = ?", id);
            case "TERRENO" -> JdbcUtil.ejecutar(c, "DELETE FROM terreno WHERE id_propiedad = ?", id);
            case "LOCAL_COMERCIAL" -> JdbcUtil.ejecutar(c, "DELETE FROM local_comercial WHERE id_propiedad = ?", id);
            default -> throw new IllegalArgumentException("Tipo de propiedad anterior no soportado: " + tipoAnterior);
        }
    }

    @Override
    public Optional<Propiedad> buscarPorId(String idPropiedad) {
        Optional<Propiedad> p = db.usar(c -> JdbcUtil.consultarUno(c, SELECT + "WHERE p.id_propiedad = ?",
                PropiedadDaoJdbc::mapear, JdbcUtil.id(idPropiedad)));
        p.ifPresent(this::cargarDocumentos);
        return p;
    }

    @Override
    public List<Propiedad> listarPorAsesor(String idAsesor) {
        List<Propiedad> lista = db.usar(c -> JdbcUtil.consultar(c,
                SELECT + "WHERE p.id_asesor = ? ORDER BY p.id_propiedad", PropiedadDaoJdbc::mapear,
                JdbcUtil.id(idAsesor)));
        lista.forEach(this::cargarDocumentos);
        return lista;
    }

    @Override
    public List<Propiedad> listarPorPropietario(String idPersona) {
        List<Propiedad> lista = db.usar(c -> JdbcUtil.consultar(c,
                SELECT + "WHERE p.id_propiedad IN (SELECT id_propiedad FROM persona_propiedad WHERE id_persona = ?) "
                        + "ORDER BY p.id_propiedad",
                PropiedadDaoJdbc::mapear, JdbcUtil.id(idPersona)));
        lista.forEach(this::cargarDocumentos);
        return lista;
    }

    @Override
    public void actualizarEstado(String idPropiedad, String estado) {
        db.usar(c -> JdbcUtil.ejecutar(c, "UPDATE propiedad SET estado = ? WHERE id_propiedad = ?",
                estado, JdbcUtil.id(idPropiedad)));
    }

    @Override
    public void actualizarEstadoExpediente(String idPropiedad, String estadoExpediente) {
        db.usar(c -> JdbcUtil.ejecutar(c, "UPDATE propiedad SET estado_expediente = ? WHERE id_propiedad = ?",
                estadoExpediente, JdbcUtil.id(idPropiedad)));
    }

    @Override
    public void eliminar(String idPropiedad) {
        db.usar(c -> JdbcUtil.ejecutar(c, "DELETE FROM propiedad WHERE id_propiedad = ?", JdbcUtil.id(idPropiedad)));
    }

    /** Completa los tres documentos obligatorios y los opcionales (consultas posteriores al listado). */
    private void cargarDocumentos(Propiedad p) {
        for (DocumentoPdf d : documentoDao.listarVigentesPorPropiedad(p.getIdPropiedad())) {
            switch (d.getCategoria()) {
                case DocumentoPdf.CAT_DOC_PROPIEDAD -> p.setDocPropiedad(d);
                case DocumentoPdf.CAT_FICHA_CATASTRAL -> p.setFichaCatastral(d);
                case DocumentoPdf.CAT_IMPUESTO_MUNICIPAL -> p.setImpuestoMunicipal(d);
                default -> { }
            }
        }
        documentoDao.listarOpcionales(p.getIdPropiedad()).forEach(p::agregarDocOpcional);
    }

    private static Propiedad mapear(ResultSet rs) throws SQLException {
        Propiedad p = PropiedadFactory.crear(rs.getString("tipo_propiedad"));
        p.setIdPropiedad(rs.getString("id_propiedad"));
        p.setTipoOperacion(JdbcUtil.texto(rs, "tipo_operacion"));
        p.setMts2(rs.getBigDecimal("mts2").stripTrailingZeros().toPlainString());
        p.setPrecio(rs.getBigDecimal("precio").doubleValue());
        p.setDireccion(JdbcUtil.texto(rs, "direccion"));
        p.setDescripcion(JdbcUtil.texto(rs, "descripcion"));
        p.setEstado(JdbcUtil.texto(rs, "estado"));
        p.setEstadoExpediente(JdbcUtil.texto(rs, "estado_expediente"));
        if (p instanceof Casa x) {
            x.setUrbanizacionCerrada(rs.getBoolean("urbanizacion_cerrada"));
            x.setTipoDeCasa(JdbcUtil.texto(rs, "tipo_de_casa"));
        } else if (p instanceof Apartamento x) {
            x.setTipoApto(JdbcUtil.texto(rs, "tipo_apto"));
            x.setPiso(JdbcUtil.texto(rs, "piso"));
            x.setNroApto(JdbcUtil.texto(rs, "nro_apto"));
            x.setPuestosEstacionamiento(rs.getInt("apto_puestos"));
            x.setTieneMaletero(rs.getBoolean("tiene_maletero"));
        } else if (p instanceof Oficina x) {
            x.setTipoEdificacion(JdbcUtil.texto(rs, "tipo_edificacion"));
            x.setPuestosEstacionamiento(rs.getInt("ofi_puestos"));
            x.setControlDeAcesso(rs.getBoolean("control_de_acceso"));
        } else if (p instanceof Terreno x) {
            x.setVarUrbanaTerreno(JdbcUtil.texto(rs, "var_urbana_terreno"));
            x.setTopografia(JdbcUtil.texto(rs, "topografia"));
        } else if (p instanceof LocalComercial x) {
            x.setUbicacionLocal(JdbcUtil.texto(rs, "ubicacion_local"));
        }
        return p;
    }
}
