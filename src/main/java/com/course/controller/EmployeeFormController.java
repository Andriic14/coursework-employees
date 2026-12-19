package com.course.controller;

import com.course.dao.DepartmentDao;
import com.course.dao.EmployeeDao;
import com.course.model.Department;
import com.course.model.Employee;
import com.course.util.AlertUtil;
import com.course.util.Validator;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Форма додавання / редагування працівника.
 */
public class EmployeeFormController {

    /** Максимальний номер підрозділу, який вміщує emp.deptno (numeric(2)). */
    private static final int MAX_EMP_DEPTNO = 99;

    private final EmployeeDao employeeDao = new EmployeeDao();
    private final DepartmentDao departmentDao = new DepartmentDao();

    private Employee editing; // null = режим додавання
    private boolean saved;

    @FXML private TextField empnoField;
    @FXML private TextField enameField;
    @FXML private TextField jobField;
    @FXML private TextField mgrField;
    @FXML private DatePicker hiredatePicker;
    @FXML private TextField salField;
    @FXML private TextField commField;
    @FXML private ComboBox<Department> deptCombo;

    @FXML
    private void initialize() {
        try {
            List<Department> departments = departmentDao.findAll().stream()
                    .filter(d -> d.getDeptno() <= MAX_EMP_DEPTNO)
                    .toList();
            deptCombo.getItems().add(null); // порожній пункт = без підрозділу
            deptCombo.getItems().addAll(departments);
        } catch (SQLException e) {
            AlertUtil.showError("Помилка бази даних",
                    "Не вдалося завантажити підрозділи:\n" + e.getMessage());
        }
    }

    /** Викликається перед показом вікна: заповнює поля для редагування. */
    public void setEmployee(Employee employee) {
        this.editing = employee;
        if (employee == null) {
            return;
        }
        empnoField.setText(String.valueOf(employee.getEmpno()));
        empnoField.setDisable(true);
        enameField.setText(employee.getEname());
        jobField.setText(employee.getJob());
        mgrField.setText(employee.getMgr() == null ? "" : String.valueOf(employee.getMgr()));
        hiredatePicker.setValue(employee.getHiredate());
        salField.setText(employee.getSal() == null ? "" : employee.getSal().toPlainString());
        commField.setText(employee.getComm() == null ? "" : employee.getComm().toPlainString());
        if (employee.getDeptno() != null) {
            deptCombo.getItems().stream()
                    .filter(d -> d != null && d.getDeptno() == employee.getDeptno())
                    .findFirst()
                    .ifPresent(deptCombo::setValue);
        }
    }

    public boolean isSaved() {
        return saved;
    }

    @FXML
    private void onSave() {
        String error = validate();
        if (error != null) {
            AlertUtil.showWarning("Невірні дані", error);
            return;
        }

        Employee e = readForm();
        try {
            if (editing == null) {
                if (employeeDao.findById(e.getEmpno()).isPresent()) {
                    AlertUtil.showWarning("Невірні дані",
                            "Працівник із номером " + e.getEmpno() + " уже існує.");
                    return;
                }
                if (e.getMgr() != null && employeeDao.findById(e.getMgr()).isEmpty()) {
                    AlertUtil.showWarning("Невірні дані",
                            "Керівника з номером " + e.getMgr() + " не існує.");
                    return;
                }
                employeeDao.insert(e);
            } else {
                if (e.getMgr() != null && e.getMgr() == e.getEmpno()) {
                    AlertUtil.showWarning("Невірні дані",
                            "Працівник не може бути керівником сам собі.");
                    return;
                }
                if (e.getMgr() != null && employeeDao.findById(e.getMgr()).isEmpty()) {
                    AlertUtil.showWarning("Невірні дані",
                            "Керівника з номером " + e.getMgr() + " не існує.");
                    return;
                }
                employeeDao.update(e);
            }
            saved = true;
            close();
        } catch (SQLException ex) {
            AlertUtil.showError("Помилка бази даних",
                    "Не вдалося зберегти працівника:\n" + ex.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        close();
    }

    /** @return текст першої помилки або null, якщо всі поля коректні */
    private String validate() {
        String error;
        if (editing == null && (error = Validator.checkEmpno(empnoField.getText())) != null) return error;
        if ((error = Validator.checkName(enameField.getText())) != null) return error;
        if ((error = Validator.checkJob(jobField.getText())) != null) return error;
        if ((error = Validator.checkMgr(mgrField.getText())) != null) return error;
        if ((error = Validator.checkHiredate(hiredatePicker.getValue())) != null) return error;
        if ((error = Validator.checkSalary(salField.getText())) != null) return error;
        return Validator.checkCommission(commField.getText());
    }

    private Employee readForm() {
        int empno = editing != null
                ? editing.getEmpno()
                : Validator.parseInt(empnoField.getText());
        Integer mgr = mgrField.getText().isBlank() ? null : Validator.parseInt(mgrField.getText());
        BigDecimal sal = Validator.parseDecimal(salField.getText());
        BigDecimal comm = commField.getText().isBlank()
                ? null : Validator.parseDecimal(commField.getText());
        Department dept = deptCombo.getValue();

        return new Employee(empno,
                enameField.getText().trim().toUpperCase(),
                jobField.getText().trim().toUpperCase(),
                mgr,
                hiredatePicker.getValue(),
                sal,
                comm,
                dept == null ? null : dept.getDeptno());
    }

    private void close() {
        ((Stage) enameField.getScene().getWindow()).close();
    }
}