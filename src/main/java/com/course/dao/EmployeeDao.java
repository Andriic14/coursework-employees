package com.course.dao;

import com.course.db.DatabaseConnection;
import com.course.db.JdbcUtil;
import com.course.model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Доступ до таблиці emp: перегляд, додавання, редагування, видалення.
 */
public class EmployeeDao {

    /** Спільна частина SELECT: працівник + назва його підрозділу. */
    private static final String SELECT_WITH_DEPT = "SELECT e.empno, e.ename, e.job, e.mgr, e.hiredate, e.sal, e.comm, "
            + "e.deptno, d.dname "
            + "FROM emp e LEFT JOIN dept d ON e.deptno = d.deptno";

    public List<Employee> findAll() throws SQLException {
        String sql = SELECT_WITH_DEPT + " ORDER BY e.empno";
        List<Employee> result = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        }
        return result;
    }

    public Optional<Employee> findById(int empno) throws SQLException {
        String sql = SELECT_WITH_DEPT + " WHERE e.empno = ?";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, empno);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public void insert(Employee e) throws SQLException {
        String sql = "INSERT INTO emp (empno, ename, job, mgr, hiredate, sal, comm, deptno) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, e.getEmpno());
            ps.setString(2, e.getEname());
            ps.setString(3, e.getJob());
            JdbcUtil.setNullableInt(ps, 4, e.getMgr());
            JdbcUtil.setNullableDate(ps, 5, e.getHiredate());
            ps.setBigDecimal(6, e.getSal());
            ps.setBigDecimal(7, e.getComm());
            JdbcUtil.setNullableInt(ps, 8, e.getDeptno());
            ps.executeUpdate();
        }
    }

    /** @return true, якщо запис знайдено й оновлено */
    public boolean update(Employee e) throws SQLException {
        String sql = "UPDATE emp SET ename = ?, job = ?, mgr = ?, hiredate = ?, "
                + "sal = ?, comm = ?, deptno = ? WHERE empno = ?";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, e.getEname());
            ps.setString(2, e.getJob());
            JdbcUtil.setNullableInt(ps, 3, e.getMgr());
            JdbcUtil.setNullableDate(ps, 4, e.getHiredate());
            ps.setBigDecimal(5, e.getSal());
            ps.setBigDecimal(6, e.getComm());
            JdbcUtil.setNullableInt(ps, 7, e.getDeptno());
            ps.setInt(8, e.getEmpno());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Видаляє працівника. Через ON DELETE CASCADE разом із ним
     * видаляються всі його підлеглі (прямі та непрямі).
     *
     * @return true, якщо запис було видалено
     */
    public boolean delete(int empno) throws SQLException {
        String sql = "DELETE FROM emp WHERE empno = ?";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, empno);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Кількість усіх підлеглих працівника (прямих і непрямих).
     * Потрібна, щоб попередити користувача перед каскадним видаленням.
     */
    public int countSubordinates(int empno) throws SQLException {
        String sql = "WITH RECURSIVE sub AS ("
                + "  SELECT empno FROM emp WHERE mgr = ? "
                + "  UNION "
                + "  SELECT e.empno FROM emp e JOIN sub s ON e.mgr = s.empno"
                + ") SELECT COUNT(*) FROM sub";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, empno);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /**
     * Пошук і фільтрація працівників.
     *
     * @param job         частина назви посади (null або порожньо = без обмеження)
     * @param deptno      номер підрозділу (null = усі підрозділи)
     * @param hiredateAsc true = від найстаріших до новіших, false = навпаки
     */
    public List<Employee> search(String job, Integer deptno, boolean hiredateAsc)
            throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_WITH_DEPT + " WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (job != null && !job.isBlank()) {
            sql.append(" AND UPPER(e.job) LIKE ?");
            params.add("%" + job.trim().toUpperCase() + "%");
        }
        if (deptno != null) {
            sql.append(" AND e.deptno = ?");
            params.add(deptno);
        }
        // Напрямок сортування не є параметром (? тут не працює),
        // тому вибирається з двох фіксованих варіантів, а не з тексту користувача.
        sql.append(" ORDER BY e.hiredate ").append(hiredateAsc ? "ASC" : "DESC")
                .append(", e.empno");

        List<Employee> result = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        }
        return result;
    }

    /** Скільком працівникам виповнилося не менше minYears років стажу. */
    public int countWithTenure(int minYears) throws SQLException {
        String sql = "SELECT COUNT(*) FROM emp WHERE hiredate <= ?";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            JdbcUtil.setNullableDate(ps, 1, LocalDate.now().minusYears(minYears));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /**
     * Підвищує зарплату на percent відсотків усім, чий стаж не менший за minYears.
     * Це один UPDATE, тому він виконується атомарно: або оновлюються всі, або
     * жоден.
     *
     * @return кількість оновлених працівників
     */
    public int raiseSalaryByTenure(int minYears, BigDecimal percent) throws SQLException {
        String sql = "UPDATE emp SET sal = ROUND(sal * (1 + ? / 100), 2) WHERE hiredate <= ?";
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, percent);
            JdbcUtil.setNullableDate(ps, 2, LocalDate.now().minusYears(minYears));
            return ps.executeUpdate();
        }
    }

    /**
     * Працівники підрозділу з найбільшим стажем, тобто з найранішою датою
     * прийняття.
     * Якщо таких кілька (однакова дата), повертаються всі. Порожній список = у
     * підрозділі нікого немає.
     */
    public List<Employee> findLongestServing(int deptno) throws SQLException {
        String sql = SELECT_WITH_DEPT
                + " WHERE e.deptno = ? AND e.hiredate = "
                + "(SELECT MIN(hiredate) FROM emp WHERE deptno = ?)"
                + " ORDER BY e.empno";
        List<Employee> result = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, deptno);
            ps.setInt(2, deptno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        }
        return result;
    }

    /**
     * Додає працівника або оновлює існуючого, не чіпаючи керівника.
     * Керівника проставляє updateManager, коли всі працівники вже є в базі.
     */
    public void upsertWithoutManager(Connection con, Employee e) throws SQLException {
        String sql = "INSERT INTO emp (empno, ename, job, mgr, hiredate, sal, comm, deptno) "
                + "VALUES (?, ?, ?, NULL, ?, ?, ?, ?) "
                + "ON CONFLICT (empno) DO UPDATE SET ename = EXCLUDED.ename, job = EXCLUDED.job, "
                + "hiredate = EXCLUDED.hiredate, sal = EXCLUDED.sal, comm = EXCLUDED.comm, "
                + "deptno = EXCLUDED.deptno";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, e.getEmpno());
            ps.setString(2, e.getEname());
            ps.setString(3, e.getJob());
            JdbcUtil.setNullableDate(ps, 4, e.getHiredate());
            ps.setBigDecimal(5, e.getSal());
            ps.setBigDecimal(6, e.getComm());
            JdbcUtil.setNullableInt(ps, 7, e.getDeptno());
            ps.executeUpdate();
        }
    }

    /** Проставляє керівника (або NULL) для вже існуючого працівника. */
    public void updateManager(Connection con, int empno, Integer mgr) throws SQLException {
        String sql = "UPDATE emp SET mgr = ? WHERE empno = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            JdbcUtil.setNullableInt(ps, 1, mgr);
            ps.setInt(2, empno);
            ps.executeUpdate();
        }
    }

    private Employee map(ResultSet rs) throws SQLException {
        Employee e = new Employee(
                rs.getInt("empno"),
                rs.getString("ename"),
                rs.getString("job"),
                JdbcUtil.getNullableInt(rs, "mgr"),
                JdbcUtil.getLocalDate(rs, "hiredate"),
                rs.getBigDecimal("sal"),
                rs.getBigDecimal("comm"),
                JdbcUtil.getNullableInt(rs, "deptno"));
        e.setDeptName(rs.getString("dname"));
        return e;
    }
}