package com.course.service;

/**
 * Файл імпорту має неправильний формат або некоректні дані.
 */
public class ImportException extends Exception {

    public ImportException(String message) {
        super(message);
    }

    public ImportException(String message, Throwable cause) {
        super(message, cause);
    }
}