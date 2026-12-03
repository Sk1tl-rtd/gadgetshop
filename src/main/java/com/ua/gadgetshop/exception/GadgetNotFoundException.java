package com.ua.gadgetshop.exception;

/** Гаджет не знайдено. Статус 404 формує GlobalExceptionHandler. */
public class GadgetNotFoundException extends RuntimeException {
    public GadgetNotFoundException(Long id) {
        super("Гаджет з id=" + id + " не знайдено");
    }
}
