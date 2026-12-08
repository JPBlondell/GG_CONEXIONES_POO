package com.inmobiliaria.dao;

import java.util.function.Supplier;

/**
 * Limite transaccional. Todo lo que se ejecute dentro comparte una unica transaccion:
 * commit si termina bien, rollback ante cualquier RuntimeException. Si ya hay una transaccion
 * abierta, el trabajo se une a ella.
 */
public interface Transaccion {

    <T> T ejecutar(Supplier<T> trabajo);

    void ejecutarSinResultado(Runnable trabajo);
}
