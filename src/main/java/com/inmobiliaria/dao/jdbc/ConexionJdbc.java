package com.inmobiliaria.dao.jdbc;

import com.inmobiliaria.config.AppConfig;
import com.inmobiliaria.dao.Transaccion;
import com.inmobiliaria.excepcion.NegocioException;
import com.inmobiliaria.excepcion.PersistenciaException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Objects;
import java.util.function.Supplier;
import javax.sql.DataSource;

/**
 * Punto unico de acceso a PostgreSQL: soporta DataSource (pool HikariCP en Spring Boot) o
 * DriverManager (AppConfig en modo escritorio/consola) y administra transacciones por hilo.
 * Dentro de {@link #ejecutar} todos los DAOs comparten la misma conexion; fuera de una
 * transaccion cada operacion usa una conexion propia con auto-commit.
 */
public class ConexionJdbc implements Transaccion {

    private final DataSource dataSource;
    private final String url;
    private final String usuario;
    private final String clave;
    private final ThreadLocal<Connection> enTransaccion = new ThreadLocal<>();

    public ConexionJdbc(AppConfig config) {
        this.dataSource = null;
        this.url = config.dbUrl();
        this.usuario = config.dbUser();
        this.clave = config.dbPassword();
    }

    public ConexionJdbc(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "DataSource es obligatorio");
        this.url = "DataSource";
        this.usuario = null;
        this.clave = null;
    }

    private Connection abrir() throws SQLException {
        if (dataSource != null) {
            return dataSource.getConnection();
        }
        return DriverManager.getConnection(url, usuario, clave);
    }

    /** Verifica que se puede conectar; lanza PersistenciaException con un mensaje util si no. */
    public void probarConexion() {
        try (Connection c = abrir()) {
            if (!c.isValid(3)) {
                throw new SQLException("La conexion no es valida");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo conectar a PostgreSQL (" + url + "): " + e.getMessage()
                    + ". Revise INMOBILIARIA_DB_URL / INMOBILIARIA_DB_USER / INMOBILIARIA_DB_PASSWORD y que el driver postgresql este en el classpath.", e);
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
        String sqlState = e.getSQLState();
        if (e instanceof SQLIntegrityConstraintViolationException
                || (sqlState != null && sqlState.startsWith("23"))) {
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
                    c.setAutoCommit(true);
                } catch (SQLException ignorado) {
                    // restauracion de mejor esfuerzo antes de devolver al pool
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
