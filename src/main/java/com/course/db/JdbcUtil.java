package com.course.db;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;

/**
 * Допоміжні методи для коректної роботи зі значеннями NULL у JDBC.
 */
public final class JdbcUtil {

    private JdbcUtil() {
    }

    /** Читає числову колонку, повертає null, якщо в базі NULL. */
    public static Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    /** Читає колонку DATE як LocalDate (або null). */
    public static LocalDate getLocalDate(ResultSet rs, String column) throws SQLException {
        Date date = rs.getDate(column);
        return date == null ? null : date.toLocalDate();
    }

    /** Підставляє Integer у параметр запиту, а для null записує SQL NULL. */
    public static void setNullableInt(PreparedStatement ps, int index, Integer value)
            throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    /** Підставляє LocalDate у параметр запиту, а для null записує SQL NULL. */
    public static void setNullableDate(PreparedStatement ps, int index, LocalDate value)
            throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setDate(index, Date.valueOf(value));
        }
    }
}