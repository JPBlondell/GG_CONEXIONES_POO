package com.inmobiliaria.dao.jdbc;

import java.sql.SQLException;

@FunctionalInterface
public interface SqlFunction<T, R> {
    R aplicar(T t) throws SQLException;
}
