package com.inmobiliaria.dao.jdbc;

import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.util.Fechas;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Helpers JDBC para PostgreSQL: siempre PreparedStatement con parametros, nunca concatenacion. */
final class JdbcUtil {

    @FunctionalInterface
    interface FilaMapper<T> {
        T mapear(ResultSet rs) throws SQLException;
    }

    private JdbcUtil() {
    }

    static long id(String id) {
        try {
            return Long.parseLong(id.trim());
        } catch (RuntimeException e) {
            throw new NegocioException("Identificador no valido: '" + id + "'");
        }
    }

    static String texto(ResultSet rs, String columna) throws SQLException {
        String v = rs.getString(columna);
        return v == null ? "" : v;
    }

    static String nullSiVacio(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    static String fechaHora(ResultSet rs, String columna) throws SQLException {
        Timestamp t = rs.getTimestamp(columna);
        return t == null ? "" : t.toLocalDateTime().format(Fechas.FECHA_HORA);
    }

    static Timestamp timestampAhora() {
        return Timestamp.valueOf(LocalDateTime.now());
    }

    private static void asignar(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            if (p == null) {
                ps.setObject(i + 1, null);
            } else if (p instanceof BigDecimal bd) {
                ps.setBigDecimal(i + 1, bd);
            } else if (p instanceof Date d) {
                ps.setDate(i + 1, d);
            } else if (p instanceof Timestamp ts) {
                ps.setTimestamp(i + 1, ts);
            } else {
                ps.setObject(i + 1, p);
            }
        }
    }

    static int ejecutar(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            asignar(ps, params);
            return ps.executeUpdate();
        }
    }

    /** INSERT con clausula RETURNING <columna_id> de PostgreSQL que devuelve la clave autogenerada. */
    static long insertar(Connection c, String sqlConReturning, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sqlConReturning)) {
            asignar(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
                throw new SQLException("El INSERT ... RETURNING no devolvio una clave generada");
            }
        }
    }

    static <T> List<T> consultar(Connection c, String sql, FilaMapper<T> mapper, Object... params)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            asignar(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> lista = new ArrayList<>();
                while (rs.next()) {
                    lista.add(mapper.mapear(rs));
                }
                return lista;
            }
        }
    }

    static <T> Optional<T> consultarUno(Connection c, String sql, FilaMapper<T> mapper, Object... params)
            throws SQLException {
        List<T> lista = consultar(c, sql, mapper, params);
        return lista.isEmpty() ? Optional.empty() : Optional.of(lista.get(0));
    }

    /** Escapa % _ y \ para usar un texto del usuario dentro de ILIKE ... ESCAPE '\'. */
    static String patronLike(String texto) {
        String e = texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + e + "%";
    }
}
