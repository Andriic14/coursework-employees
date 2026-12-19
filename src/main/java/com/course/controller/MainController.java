package com.course.controller;

import com.course.dao.EmployeeDao;
import com.course.model.Employee;
import com.course.util.AlertUtil;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Контролер головного вікна: таблиця працівників.
 */
public class MainController {

    private final EmployeeDao employeeDao = new EmployeeDao();
    private final ObservableList<Employee> employees = FXCollections.observableArrayList();

    @FXML private TableView<Employee> employeeTable;
    @FXML private TableColumn<Employee, Integer> colEmpno;
    @FXML private TableColumn<Employee, String> colName;
    @FXML private TableColumn<Employee, String> colJob;
    @FXML private TableColumn<Employee, Integer> colMgr;
    @FXML private TableColumn<Employee, LocalDate> colHiredate;
    @FXML private TableColumn<Employee, Integer> colYears;
    @FXML private TableColumn<Employee, BigDecimal> colSal;
    @FXML private TableColumn<Employee, BigDecimal> colComm;
    @FXML private TableColumn<Employee, String> colDept;
    @FXML private Label statusLabel;

    @FXML
    private void initialize() {
        // Кожна колонка знає, яке значення взяти з об'єкта Employee
        colEmpno.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getEmpno()));
        colName.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getEname()));
        colJob.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getJob()));
        colMgr.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getMgr()));
        colHiredate.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getHiredate()));
        colYears.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getYearsOfService()));
        colSal.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getSal()));
        colComm.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getComm()));
        colDept.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getDeptName()));

        employeeTable.setItems(employees);
        loadEmployees();
    }

    /** Завантажує всіх працівників із бази й оновлює таблицю. */
    private void loadEmployees() {
        try {
            List<Employee> list = employeeDao.findAll();
            employees.setAll(list);
            statusLabel.setText("Працівників: " + list.size());
        } catch (SQLException e) {
            AlertUtil.showError("Помилка бази даних",
                    "Не вдалося завантажити працівників:\n" + e.getMessage());
        }
    }
}