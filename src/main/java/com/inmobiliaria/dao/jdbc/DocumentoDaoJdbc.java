package com.inmobiliaria.dao.jdbc;

import com.inmobiliaria.dao.DocumentoDao;
import com.inmobiliaria.dominio.DocOpcional;
import com.inmobiliaria.dominio.DocumentoPdf;
import com.inmobiliaria.excepcion.NegocioException;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class DocumentoDaoJdbc implements DocumentoDao {

    private static final String COLUMNAS = "d.id_documento, d.categoria, d.ruta_relativa, "
            + "d.nombre_archivo_almacenado, d.nombre_original, d.tamano_bytes, d.hash_sha256, d.estado, "
            + "d.motivo_rechazo, d.fecha_subida, d.fecha_vencimiento";

    private final ConexionJdbc db;

    public DocumentoDaoJdbc(ConexionJdbc db) {
        this.db = db;
    }

    @Override
    public DocumentoPdf registrar(DocumentoPdf doc, String idPropiedad, String idPersonaJuridica) {
        boolean dePropiedad = idPropiedad != null && !idPropiedad.isBlank();
        boolean dePersona = idPersonaJuridica != null && !idPersonaJuridica.isBlank();
        if (dePropiedad == dePersona) {
            throw new IllegalArgumentException("Informe exactamente una propiedad o una persona juridica");
        }
        return db.usar(c -> {
            Long prop = dePropiedad ? JdbcUtil.id(idPropiedad) : null;
            Long pers = dePersona ? JdbcUtil.id(idPersonaJuridica) : null;
            if (!DocumentoPdf.CAT_OPCIONAL.equals(doc.getCategoria())) {
                // la version anterior pasa a historial
                if (dePropiedad) {
                    JdbcUtil.ejecutar(c, "UPDATE documento_pdf SET es_vigente = FALSE "
                            + "WHERE id_propiedad = ? AND categoria = ? AND es_vigente = TRUE",
                            prop, doc.getCategoria());
                } else {
                    JdbcUtil.ejecutar(c, "UPDATE documento_pdf SET es_vigente = FALSE "
                            + "WHERE id_persona_juridica = ? AND categoria = ? AND es_vigente = TRUE",
                            pers, doc.getCategoria());
                }
            }
            long id = JdbcUtil.insertar(c,
                    "INSERT INTO documento_pdf (id_propiedad, id_persona_juridica, categoria, ruta_relativa, "
                            + "nombre_archivo_almacenado, nombre_original, tamano_bytes, hash_sha256, estado, "
                            + "fecha_subida, fecha_vencimiento, es_vigente) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE) RETURNING id_documento",
                    prop, pers, doc.getCategoria(), doc.getRutaArchivo(), doc.getNombreArchivo(),
                    doc.getNombreOriginal(), doc.getTamanoBytes(), doc.getHashSha256(), doc.getEstado(),
                    JdbcUtil.timestampAhora(), fechaVencimiento(doc));
            doc.setIdDocumento(String.valueOf(id));
            doc.setFechaSubida(leerFechaSubida(c, id));
            return doc;
        });
    }

    @Override
    public Optional<DocumentoConDueno> buscarPorId(String idDocumento) {
        return db.usar(c -> JdbcUtil.consultarUno(c,
                "SELECT d.id_propiedad, d.id_persona_juridica, " + COLUMNAS
                        + " FROM documento_pdf d WHERE d.id_documento = ?",
                rs -> {
                    DocumentoPdf d = mapear(rs);
                    String idProp = rs.getString("id_propiedad");
                    String idPers = rs.getString("id_persona_juridica");
                    return new DocumentoConDueno(d, idProp, idPers);
                },
                JdbcUtil.id(idDocumento)));
    }

    private static String leerFechaSubida(java.sql.Connection c, long id) throws SQLException {
        return JdbcUtil.consultarUno(c, "SELECT fecha_subida FROM documento_pdf WHERE id_documento = ?",
                rs -> JdbcUtil.fechaHora(rs, "fecha_subida"), id).orElse("");
    }

    private static Date fechaVencimiento(DocumentoPdf doc) {
        if (doc.getFechaVencimiento().isBlank()) {
            return null;
        }
        try {
            return Date.valueOf(LocalDate.parse(doc.getFechaVencimiento()));
        } catch (RuntimeException e) {
            throw new NegocioException("Fecha de vencimiento no valida (use yyyy-MM-dd): "
                    + doc.getFechaVencimiento());
        }
    }

    @Override
    public Optional<DocumentoPdf> buscarVigente(String idPropiedad, String idPersonaJuridica, String categoria) {
        boolean dePropiedad = idPropiedad != null && !idPropiedad.isBlank();
        String columna = dePropiedad ? "d.id_propiedad" : "d.id_persona_juridica";
        long dueno = JdbcUtil.id(dePropiedad ? idPropiedad : idPersonaJuridica);
        return db.usar(c -> JdbcUtil.consultarUno(c,
                "SELECT " + COLUMNAS + " FROM documento_pdf d WHERE " + columna
                        + " = ? AND d.categoria = ? AND d.es_vigente = TRUE ORDER BY d.id_documento DESC LIMIT 1",
                DocumentoDaoJdbc::mapear, dueno, categoria));
    }

    @Override
    public List<DocumentoPdf> listarVigentesPorPropiedad(String idPropiedad) {
        return db.usar(c -> JdbcUtil.consultar(c,
                "SELECT " + COLUMNAS + " FROM documento_pdf d WHERE d.id_propiedad = ? AND d.es_vigente = TRUE "
                        + "AND d.categoria <> 'OPCIONAL' ORDER BY d.id_documento",
                DocumentoDaoJdbc::mapear, JdbcUtil.id(idPropiedad)));
    }

    @Override
    public void actualizarEstado(String idDocumento, String estado, String motivoRechazo) {
        boolean revisado = DocumentoPdf.ESTADO_PROCESADO.equals(estado) || DocumentoPdf.ESTADO_RECHAZADO.equals(estado);
        Timestamp revision = revisado ? JdbcUtil.timestampAhora() : null;
        String motivo = DocumentoPdf.ESTADO_RECHAZADO.equals(estado) ? JdbcUtil.nullSiVacio(motivoRechazo) : null;
        int filas = db.usar(c -> JdbcUtil.ejecutar(c,
                "UPDATE documento_pdf SET estado = ?, motivo_rechazo = ?, fecha_revision = ? WHERE id_documento = ?",
                estado, motivo, revision, JdbcUtil.id(idDocumento)));
        if (filas == 0) {
            throw new NegocioException("El documento " + idDocumento + " no existe.");
        }
    }

    @Override
    public DocOpcional registrarOpcional(String idPropiedad, String nombreDoc, DocumentoPdf doc) {
        doc.setCategoria(DocumentoPdf.CAT_OPCIONAL);
        return db.usar(c -> {
            registrar(doc, idPropiedad, null);
            long idOp = JdbcUtil.insertar(c,
                    "INSERT INTO doc_opcional (id_propiedad, nombre_doc, id_documento_pdf) VALUES (?, ?, ?) "
                            + "RETURNING id_doc_opcional",
                    JdbcUtil.id(idPropiedad), nombreDoc, JdbcUtil.id(doc.getIdDocumento()));
            DocOpcional op = new DocOpcional();
            op.setIdDoc(String.valueOf(idOp));
            op.setNombreDoc(nombreDoc);
            op.setDocumento(doc);
            return op;
        });
    }

    @Override
    public List<DocOpcional> listarOpcionales(String idPropiedad) {
        return db.usar(c -> JdbcUtil.consultar(c,
                "SELECT o.id_doc_opcional, o.nombre_doc, " + COLUMNAS + " FROM doc_opcional o "
                        + "JOIN documento_pdf d ON d.id_documento = o.id_documento_pdf "
                        + "WHERE o.id_propiedad = ? ORDER BY o.id_doc_opcional",
                rs -> {
                    DocOpcional op = new DocOpcional();
                    op.setIdDoc(rs.getString("id_doc_opcional"));
                    op.setNombreDoc(JdbcUtil.texto(rs, "nombre_doc"));
                    op.setDocumento(mapear(rs));
                    return op;
                }, JdbcUtil.id(idPropiedad)));
    }

    @Override
    public List<String> listarRutasPorPropiedad(String idPropiedad) {
        return db.usar(c -> JdbcUtil.consultar(c,
                "SELECT ruta_relativa FROM documento_pdf WHERE id_propiedad = ?",
                rs -> rs.getString("ruta_relativa"), JdbcUtil.id(idPropiedad)));
    }

    @Override
    public List<String> listarRutasPorPersonaJuridica(String idPersona) {
        return db.usar(c -> JdbcUtil.consultar(c,
                "SELECT ruta_relativa FROM documento_pdf WHERE id_persona_juridica = ?",
                rs -> rs.getString("ruta_relativa"), JdbcUtil.id(idPersona)));
    }

    @Override
    public void eliminarPorPropiedad(String idPropiedad) {
        long id = JdbcUtil.id(idPropiedad);
        db.usar(c -> {
            JdbcUtil.ejecutar(c, "DELETE FROM doc_opcional WHERE id_propiedad = ?", id);
            return JdbcUtil.ejecutar(c, "DELETE FROM documento_pdf WHERE id_propiedad = ?", id);
        });
    }

    @Override
    public void eliminarPorPersonaJuridica(String idPersona) {
        db.usar(c -> JdbcUtil.ejecutar(c, "DELETE FROM documento_pdf WHERE id_persona_juridica = ?",
                JdbcUtil.id(idPersona)));
    }

    static DocumentoPdf mapear(ResultSet rs) throws SQLException {
        DocumentoPdf d = new DocumentoPdf();
        d.setIdDocumento(rs.getString("id_documento"));
        d.setCategoria(JdbcUtil.texto(rs, "categoria"));
        d.setRutaArchivo(JdbcUtil.texto(rs, "ruta_relativa"));
        d.setNombreArchivo(JdbcUtil.texto(rs, "nombre_archivo_almacenado"));
        d.setNombreOriginal(JdbcUtil.texto(rs, "nombre_original"));
        d.setTamanoBytes(rs.getLong("tamano_bytes"));
        d.setHashSha256(JdbcUtil.texto(rs, "hash_sha256"));
        d.setEstado(JdbcUtil.texto(rs, "estado"));
        d.setMotivoRechazo(JdbcUtil.texto(rs, "motivo_rechazo"));
        d.setFechaSubida(JdbcUtil.fechaHora(rs, "fecha_subida"));
        Date venc = rs.getDate("fecha_vencimiento");
        d.setFechaVencimiento(venc == null ? "" : venc.toLocalDate().toString());
        return d;
    }
}
