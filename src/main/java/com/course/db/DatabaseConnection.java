package com.course.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Зберігає параметри підключення до PostgreSQL і створює з'єднання через JDBC.
 */
public final class DatabaseConnection {

    private static final int LOGIN_TIMEOUT_SECONDS = 5;

    private static String url;
    private static String user;
    private static String password;

    private DatabaseConnection() {
    }

    /**
     * Перевіряє підключення і, якщо воно успішне, запам'ятовує параметри.
     *
     * @throws SQLException якщо підключитися не вдалося
     */
    public static void configure(String url, String user, String password) throws SQLException {
        DriverManager.setLoginTimeout(LOGIN_TIMEOUT_SECONDS);
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            if (!connection.isValid(LOGIN_TIMEOUT_SECONDS)) {
                throw new SQLException("З'єднання з базою не пройшло перевірку");
            }
            DatabaseConnection.url = url;
            DatabaseConnection.user = user;
            DatabaseConnection.password = password;
        }
    }

    /** Створює нове з'єднання. Закривати його має викликач (try-with-resources). */
    public static Connection getConnection() throws SQLException {
        if (url == null) {
            throw new IllegalStateException("Підключення до бази не налаштоване");
        }
        return DriverManager.getConnection(url, user, password);
    }

    public static boolean isConfigured() {
        return url != null;
    }
}