package com.course.dao;

import com.course.db.DatabaseConnection;
import com.course.model.Department;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Доступ до таблиці dept: перегляд, додавання, редагування, видалення.
 */
public class DepartmentDao {

    private static final String SELECT_ALL = "SELECT deptno, dname, loc FROM dept";

    public List<Department> findAll() throws SQLException {
        String sql = SELECT_ALL + " ORDER BY deptno";
        List<Department> result = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        }
        return result;
    }

    public Optional<Department> findById(int deptno) throws SQLException {
        String sql = SELECT_ALL + " WHERE deptno = ?";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, deptno);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public void insert(Department d) throws SQLException {
        String sql = "INSERT INTO dept (deptno, dname, loc) VALUES (?, ?, ?)";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, d.getDeptno());
            ps.setString(2, d.getDname());
            ps.setString(3, d.getLoc());
            ps.executeUpdate();
        }
    }

    /** @return true, якщо запис знайдено й оновлено */
    public boolean update(Department d) throws SQLException {
        String sql = "UPDATE dept SET dname = ?, loc = ? WHERE deptno = ?";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, d.getDname());
            ps.setString(2, d.getLoc());
            ps.setInt(3, d.getDeptno());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Видаляє підрозділ. Якщо в ньому є працівники, база кине SQLException
     * із SQLState 23503 (порушення зовнішнього ключа).
     *
     * @return true, якщо запис було видалено
     */
    public boolean delete(int deptno) throws SQLException {
        String sql = "DELETE FROM dept WHERE deptno = ?";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, deptno);
            return ps.executeUpdate() > 0;
        }
    }

    /** Кількість працівників у підрозділі (для попередження перед видаленням). */
    public int countEmployees(int deptno) throws SQLException {
        String sql = "SELECT COUNT(*) FROM emp WHERE deptno = ?";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, deptno);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Додає підрозділ або оновлює існуючий. Працює у транзакції викликача. */
    public void upsert(Connection con, Department d) throws SQLException {
        String sql = "INSERT INTO dept (deptno, dname, loc) VALUES (?, ?, ?) "
                + "ON CONFLICT (deptno) DO UPDATE SET dname = EXCLUDED.dname, loc = EXCLUDED.loc";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, d.getDeptno());
            ps.setString(2, d.getDname());
            ps.setString(3, d.getLoc());
            ps.executeUpdate();
        }
    }

    private Department map(ResultSet rs) throws SQLException {
        return new Department(
                rs.getInt("deptno"),
                rs.getString("dname"),
                rs.getString("loc"));
    }
}