package com.inmobiliaria.dao.jdbc;

import com.inmobiliaria.config.AppConfig;
import com.inmobiliaria.dao.Transaccion;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.excepcion.PersistenciaException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.function.Supplier;

/**
 * Punto unico de acceso a MySQL: abre conexiones con DriverManager y administra las transacciones.
 * Dentro de {@link #ejecutar} todos los DAOs comparten la misma conexion (ligada al hilo);
 * fuera de una transaccion cada operacion usa una conexion propia con auto-commit.
 */
public class ConexionJdbc implements Transaccion {

    private final String url;
    private final String usuario;
    private final String clave;
    private final ThreadLocal<Connection> enTransaccion = new ThreadLocal<>();

    public ConexionJdbc(AppConfig config) {
        this.url = config.dbUrl();
        this.usuario = config.dbUser();
        this.clave = config.dbPassword();
    }

    private Connection abrir() throws SQLException {
        return DriverManager.getConnection(url, usuario, clave);
    }

    /** Verifica que se puede conectar; lanza PersistenciaException con un mensaje util si no. */
    public void probarConexion() {
        try (Connection c = abrir()) {
            if (!c.isValid(3)) {
                throw new SQLException("La conexion no es valida");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo conectar a MySQL (" + url + "): " + e.getMessage()
                    + ". Revise db.url/db.user/db.password y que mysql-connector-j este en el classpath.", e);
        }
    }

    /** Ejecuta {@code f} con una conexion: la de la transaccion en curso o una temporal. */
    public <R> R usar(SqlFunction<Connection, R> f) {
        Connection actual = enTransaccion.get();
        if (actual != null) {
            return aplicar(f, actual);
        }
        try (Connection nueva = abrir()) {
            return aplicar(f, nueva);
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    private <R> R aplicar(SqlFunction<Connection, R> f, Connection c) {
        try {
            return f.aplicar(c);
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    private RuntimeException traducir(SQLException e) {
        if (e instanceof SQLIntegrityConstraintViolationException) {
            return new NegocioException("Ya existe un registro con esos datos o se incumple una regla de "
                    + "integridad (" + e.getMessage() + ").", e);
        }
        return new PersistenciaException("Error de base de datos: " + e.getMessage(), e);
    }

    @Override
    public <T> T ejecutar(Supplier<T> trabajo) {
        if (enTransaccion.get() != null) {
            return trabajo.get(); // se une a la transaccion existente
        }
        Connection c = null;
        boolean confirmada = false;
        try {
            c = abrir();
            c.setAutoCommit(false);
            enTransaccion.set(c);
            T resultado = trabajo.get();
            c.commit();
            confirmada = true;
            return resultado;
        } catch (SQLException e) {
            throw traducir(e);
        } finally {
            enTransaccion.remove();
            if (c != null) {
                if (!confirmada) {
                    try {
                        c.rollback();
                    } catch (SQLException ignorado) {
                        // el cierre de la conexion descarta igualmente los cambios
                    }
                }
                try {
                    c.close();
                } catch (SQLException ignorado) {
                    // nada mas que hacer
                }
            }
        }
    }

    @Override
    public void ejecutarSinResultado(Runnable trabajo) {
        ejecutar(() -> {
            trabajo.run();
            return null;
        });
    }
}
