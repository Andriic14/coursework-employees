package com.course.service;

import com.course.dao.DepartmentDao;
import com.course.dao.EmployeeDao;
import com.course.db.DatabaseConnection;
import com.course.model.Department;
import com.course.model.Employee;
import com.course.model.ExportData;
import com.course.util.Validator;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.Set;

/**
 * Експорт і імпорт підрозділів та працівників у форматі JSON.
 */
public class TransferService {

    private static final int MAX_DEPTNO_OF_EMPLOYEE = 99; // emp.deptno = numeric(2)
    private static final int MAX_DEPTNO = 999; // dept.deptno = numeric(3)

    private final DepartmentDao departmentDao = new DepartmentDao();
    private final EmployeeDao employeeDao = new EmployeeDao();

    private final Gson gson = new GsonBuilder()
            .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
            .setPrettyPrinting()
            .serializeNulls()
            .create();

    /** Записує всі підрозділи й усіх працівників у файл. */
    public ExportData exportToFile(Path file) throws IOException, SQLException {
        ExportData data = new ExportData(departmentDao.findAll(), employeeDao.findAll());
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            gson.toJson(data, writer);
        }
        return data;
    }

    /**
     * Читає файл, перевіряє дані та імпортує їх в одній транзакції.
     * Якщо щось не так, у базі не змінюється нічого.
     */
    public ExportData importFromFile(Path file) throws IOException, ImportException, SQLException {
        ExportData data = read(file);
        validate(data);

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                for (Department d : data.getDepartments()) {
                    departmentDao.upsert(con, d);
                }
                for (Employee e : data.getEmployees()) {
                    employeeDao.upsertWithoutManager(con, e);
                }
                for (Employee e : data.getEmployees()) {
                    employeeDao.updateManager(con, e.getEmpno(), e.getMgr());
                }
                con.commit();
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
        return data;
    }

    private ExportData read(Path file) throws IOException, ImportException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            ExportData data = gson.fromJson(reader, ExportData.class);
            if (data == null) {
                throw new ImportException("Файл порожній.");
            }
            return data;
        } catch (JsonParseException e) {
            throw new ImportException("Файл має неправильний формат JSON: " + e.getMessage(), e);
        }
    }

    /** Перевіряє дані файлу тими самими правилами, що й форми застосунку. */
    private void validate(ExportData data) throws ImportException {
        if (data.getDepartments() == null || data.getEmployees() == null) {
            throw new ImportException(
                    "У файлі мають бути обидва списки: \"departments\" і \"employees\".");
        }

        Set<Integer> deptnos = new HashSet<>();
        Set<String> deptNames = new HashSet<>();
        for (Department d : data.getDepartments()) {
            if (d == null) {
                throw new ImportException("У списку підрозділів є порожній запис.");
            }
            String prefix = "Підрозділ №" + d.getDeptno() + ": ";
            if (d.getDeptno() < 1 || d.getDeptno() > MAX_DEPTNO) {
                throw new ImportException(prefix + "номер має бути від 1 до " + MAX_DEPTNO + ".");
            }
            if (d.getDname() == null || d.getDname().isBlank() || d.getDname().length() > 14) {
                throw new ImportException(prefix + "назва обов'язкова, до 14 символів.");
            }
            if (d.getLoc() != null && d.getLoc().length() > 13) {
                throw new ImportException(prefix + "розташування має бути до 13 символів.");
            }
            if (!deptnos.add(d.getDeptno())) {
                throw new ImportException(prefix + "номер повторюється у файлі.");
            }
            if (!deptNames.add(d.getDname())) {
                throw new ImportException(prefix + "назва \"" + d.getDname()
                        + "\" повторюється у файлі.");
            }
        }

        Set<Integer> empnos = new HashSet<>();
        for (Employee e : data.getEmployees()) {
            if (e == null) {
                throw new ImportException("У списку працівників є порожній запис.");
            }
            String prefix = "Працівник №" + e.getEmpno() + ": ";
            String error = firstError(
                    Validator.checkEmpno(String.valueOf(e.getEmpno())),
                    Validator.checkName(e.getEname()),
                    Validator.checkJob(e.getJob()),
                    e.getMgr() == null ? null : Validator.checkMgr(String.valueOf(e.getMgr())),
                    Validator.checkHiredate(e.getHiredate()),
                    e.getSal() == null ? "Зарплата обов'язкова."
                            : Validator.checkSalary(e.getSal().toPlainString()),
                    e.getComm() == null ? null
                            : Validator.checkCommission(e.getComm().toPlainString()));
            if (error == null && e.getMgr() != null && e.getMgr() == e.getEmpno()) {
                error = "працівник не може бути керівником сам собі.";
            }
            if (error == null && e.getDeptno() != null
                    && (e.getDeptno() < 1 || e.getDeptno() > MAX_DEPTNO_OF_EMPLOYEE)) {
                error = "номер підрозділу працівника має бути від 1 до "
                        + MAX_DEPTNO_OF_EMPLOYEE + ".";
            }
            if (error == null && !empnos.add(e.getEmpno())) {
                error = "номер повторюється у файлі.";
            }
            if (error != null) {
                throw new ImportException(prefix + error);
            }
        }
    }

    private static String firstError(String... errors) {
        for (String error : errors) {
            if (error != null) {
                return error;
            }
        }
        return null;
    }

    /**
     * Gson сам не вміє працювати з java.time, тому дату записуємо як рядок
     * "2011-11-17".
     */
    private static class LocalDateAdapter extends TypeAdapter<LocalDate> {

        @Override
        public void write(JsonWriter out, LocalDate value) throws IOException {
            if (value == null) {
                out.nullValue();
            } else {
                out.value(value.toString());
            }
        }

        @Override
        public LocalDate read(JsonReader in) throws IOException {
            if (in.peek() == JsonToken.NULL) {
                in.nextNull();
                return null;
            }
            String text = in.nextString();
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException e) {
                throw new JsonParseException("Невірна дата \"" + text
                        + "\", очікується формат РРРР-ММ-ДД.");
            }
        }
    }
}