package com.inmobiliaria.dao.jdbc;

import com.inmobiliaria.dao.DocumentoDao;
import com.inmobiliaria.dao.PersonaDao;
import com.inmobiliaria.dominio.DocumentoPdf;
import com.inmobiliaria.dominio.Persona;
import com.inmobiliaria.dominio.PersonaJuridica;
import com.inmobiliaria.dominio.PersonaNatural;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class PersonaDaoJdbc implements PersonaDao {

    private static final String SELECT = "SELECT p.id_persona, p.tipo_persona, p.doc_identidad, p.nro_telefono, "
            + "n.nombres, n.apellidos, n.rif, j.nombre_empresa, j.nombre_representante_legal "
            + "FROM persona p "
            + "LEFT JOIN persona_natural n ON n.id_persona = p.id_persona "
            + "LEFT JOIN persona_juridica j ON j.id_persona = p.id_persona ";

    private final ConexionJdbc db;
    private final DocumentoDao documentoDao;

    public PersonaDaoJdbc(ConexionJdbc db, DocumentoDao documentoDao) {
        this.db = db;
        this.documentoDao = documentoDao;
    }

    @Override
    public Persona insertar(Persona p, String idAsesorRegistro) {
        return db.usar(c -> {
            long id = JdbcUtil.insertar(c,
                    "INSERT INTO persona (tipo_persona, doc_identidad, nro_telefono, id_asesor_registro) "
                            + "VALUES (?, ?, ?, ?) RETURNING id_persona",
                    p.getTipoPersona(), p.getDocIdentidad(), JdbcUtil.nullSiVacio(p.getNroTelefono()),
                    idAsesorRegistro == null ? null : JdbcUtil.id(idAsesorRegistro));
            if (p instanceof PersonaNatural n) {
                JdbcUtil.ejecutar(c, "INSERT INTO persona_natural (id_persona, nombres, apellidos, rif) "
                        + "VALUES (?, ?, ?, ?)", id, n.getNombres(), n.getApellidos(), n.getRif());
            } else if (p instanceof PersonaJuridica j) {
                JdbcUtil.ejecutar(c, "INSERT INTO persona_juridica (id_persona, nombre_empresa, "
                        + "nombre_representante_legal) VALUES (?, ?, ?)",
                        id, j.getNombreEmpresa(), j.getNombreRepresentanteLegal());
            } else {
                throw new IllegalArgumentException("Tipo de persona no soportado: " + p.getClass());
            }
            p.setIdPersona(String.valueOf(id));
            return p;
        });
    }

    @Override
    public void actualizar(Persona p) {
        long id = JdbcUtil.id(p.getIdPersona());
        db.usar(c -> {
            JdbcUtil.ejecutar(c, "UPDATE persona SET doc_identidad = ?, nro_telefono = ? WHERE id_persona = ?",
                    p.getDocIdentidad(), JdbcUtil.nullSiVacio(p.getNroTelefono()), id);
            if (p instanceof PersonaNatural n) {
                JdbcUtil.ejecutar(c, "UPDATE persona_natural SET nombres = ?, apellidos = ?, rif = ? "
                        + "WHERE id_persona = ?", n.getNombres(), n.getApellidos(), n.getRif(), id);
            } else if (p instanceof PersonaJuridica j) {
                JdbcUtil.ejecutar(c, "UPDATE persona_juridica SET nombre_empresa = ?, "
                        + "nombre_representante_legal = ? WHERE id_persona = ?",
                        j.getNombreEmpresa(), j.getNombreRepresentanteLegal(), id);
            }
            return null;
        });
    }

    @Override
    public void eliminar(String idPersona) {
        db.usar(c -> JdbcUtil.ejecutar(c, "DELETE FROM persona WHERE id_persona = ?", JdbcUtil.id(idPersona)));
    }

    @Override
    public Optional<Persona> buscarPorId(String idPersona) {
        Optional<Persona> p = db.usar(c -> JdbcUtil.consultarUno(c, SELECT + "WHERE p.id_persona = ?",
                this::mapear, JdbcUtil.id(idPersona)));
        p.ifPresent(this::completarActas);
        return p;
    }

    @Override
    public Optional<Persona> buscarPorDocIdentidad(String docIdentidad) {
        Optional<Persona> p = db.usar(c -> JdbcUtil.consultarUno(c, SELECT + "WHERE UPPER(p.doc_identidad) = UPPER(?)",
                this::mapear, docIdentidad));
        p.ifPresent(this::completarActas);
        return p;
    }

    @Override
    public List<Persona> buscar(String texto) {
        String patron = JdbcUtil.patronLike(texto == null ? "" : texto.trim());
        return conActas(db.usar(c -> JdbcUtil.consultar(c,
                SELECT + "WHERE p.doc_identidad ILIKE ? ESCAPE '\\' "
                        + "OR n.nombres ILIKE ? ESCAPE '\\' "
                        + "OR n.apellidos ILIKE ? ESCAPE '\\' "
                        + "OR n.rif ILIKE ? ESCAPE '\\' "
                        + "OR j.nombre_empresa ILIKE ? ESCAPE '\\' "
                        + "OR j.nombre_representante_legal ILIKE ? ESCAPE '\\' "
                        + "ORDER BY p.id_persona DESC LIMIT 50",
                this::mapear, patron, patron, patron, patron, patron, patron)));
    }

    @Override
    public List<Persona> listarRelacionadasConAsesor(String idAsesor) {
        long id = JdbcUtil.id(idAsesor);
        return conActas(db.usar(c -> JdbcUtil.consultar(c,
                SELECT + "WHERE p.id_asesor_registro = ? OR p.id_persona IN ("
                        + "SELECT pp.id_persona FROM persona_propiedad pp "
                        + "JOIN propiedad pr ON pr.id_propiedad = pp.id_propiedad WHERE pr.id_asesor = ?) "
                        + "ORDER BY p.id_persona",
                this::mapear, id, id)));
    }

    @Override
    public List<Persona> listarPorPropiedad(String idPropiedad) {
        return conActas(db.usar(c -> JdbcUtil.consultar(c,
                SELECT + "WHERE p.id_persona IN (SELECT id_persona FROM persona_propiedad WHERE id_propiedad = ?) "
                        + "ORDER BY p.id_persona",
                this::mapear, JdbcUtil.id(idPropiedad))));
    }

    @Override
    public int contarInmuebles(String idPersona) {
        return db.usar(c -> JdbcUtil.consultarUno(c,
                "SELECT COUNT(*) AS total FROM persona_propiedad WHERE id_persona = ?",
                rs -> rs.getInt("total"), JdbcUtil.id(idPersona)).orElse(0));
    }

    @Override
    public boolean existeAsociacion(String idPersona, String idPropiedad) {
        return db.usar(c -> JdbcUtil.consultarUno(c,
                "SELECT 1 AS existe FROM persona_propiedad WHERE id_persona = ? AND id_propiedad = ?",
                rs -> rs.getInt("existe"), JdbcUtil.id(idPersona), JdbcUtil.id(idPropiedad)).isPresent());
    }

    @Override
    public BigDecimal sumarParticipacion(String idPropiedad) {
        return db.usar(c -> JdbcUtil.consultarUno(c,
                "SELECT COALESCE(SUM(porcentaje_participacion), 0) AS suma FROM persona_propiedad "
                        + "WHERE id_propiedad = ?",
                rs -> rs.getBigDecimal("suma"), JdbcUtil.id(idPropiedad)).orElse(BigDecimal.ZERO));
    }

    @Override
    public java.util.Map<String, BigDecimal> participacionesPorPropiedad(String idPropiedad) {
        return db.usar(c -> {
            java.util.Map<String, BigDecimal> mapa = new java.util.LinkedHashMap<>();
            JdbcUtil.consultar(c,
                    "SELECT id_persona, porcentaje_participacion FROM persona_propiedad WHERE id_propiedad = ? ORDER BY id_persona",
                    rs -> {
                        mapa.put(rs.getString("id_persona"), rs.getBigDecimal("porcentaje_participacion"));
                        return null;
                    },
                    JdbcUtil.id(idPropiedad));
            return mapa;
        });
    }

    @Override
    public void asociar(String idPersona, String idPropiedad, BigDecimal porcentaje) {
        db.usar(c -> JdbcUtil.ejecutar(c,
                "INSERT INTO persona_propiedad (id_persona, id_propiedad, porcentaje_participacion) VALUES (?, ?, ?)",
                JdbcUtil.id(idPersona), JdbcUtil.id(idPropiedad), porcentaje));
    }

    @Override
    public void desasociar(String idPersona, String idPropiedad) {
        db.usar(c -> JdbcUtil.ejecutar(c,
                "DELETE FROM persona_propiedad WHERE id_persona = ? AND id_propiedad = ?",
                JdbcUtil.id(idPersona), JdbcUtil.id(idPropiedad)));
    }

    private Persona mapear(ResultSet rs) throws SQLException {
        String id = rs.getString("id_persona");
        Persona p;
        if (PersonaJuridica.TIPO.equals(rs.getString("tipo_persona"))) {
            PersonaJuridica j = new PersonaJuridica();
            j.setNombreEmpresa(JdbcUtil.texto(rs, "nombre_empresa"));
            j.setNombreRepresentanteLegal(JdbcUtil.texto(rs, "nombre_representante_legal"));
            p = j;
        } else {
            PersonaNatural n = new PersonaNatural();
            n.setNombres(JdbcUtil.texto(rs, "nombres"));
            n.setApellidos(JdbcUtil.texto(rs, "apellidos"));
            n.setRif(JdbcUtil.texto(rs, "rif"));
            p = n;
        }
        p.setIdPersona(id);
        p.setDocIdentidad(JdbcUtil.texto(rs, "doc_identidad"));
        p.setNroTelefono(JdbcUtil.texto(rs, "nro_telefono"));
        return p;
    }

    /**
     * Las actas se cargan DESPUES de cerrar el ResultSet del listado (no se puede anidar otra
     * consulta dentro del mapeo con la misma conexion), por eso se completan aqui.
     */
    private List<Persona> conActas(List<Persona> personas) {
        for (Persona p : personas) {
            completarActas(p);
        }
        return personas;
    }

    private void completarActas(Persona p) {
        if (p instanceof PersonaJuridica j) {
            documentoDao.buscarVigente(null, j.getIdPersona(), DocumentoPdf.CAT_ACTA_CONJUNTIVA)
                    .ifPresent(j::setActaConjuntiva);
            documentoDao.buscarVigente(null, j.getIdPersona(), DocumentoPdf.CAT_ACTA_ASAMBLEAS)
                    .ifPresent(j::setActaAsambleas);
        }
    }
}
