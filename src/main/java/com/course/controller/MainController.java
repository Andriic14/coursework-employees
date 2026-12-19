package com.course.controller;

import com.course.dao.EmployeeDao;
import com.course.model.Employee;
import com.course.util.AlertUtil;
import com.course.App;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.IOException;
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

    @FXML
    private TableView<Employee> employeeTable;
    @FXML
    private TableColumn<Employee, Integer> colEmpno;
    @FXML
    private TableColumn<Employee, String> colName;
    @FXML
    private TableColumn<Employee, String> colJob;
    @FXML
    private TableColumn<Employee, Integer> colMgr;
    @FXML
    private TableColumn<Employee, LocalDate> colHiredate;
    @FXML
    private TableColumn<Employee, Integer> colYears;
    @FXML
    private TableColumn<Employee, BigDecimal> colSal;
    @FXML
    private TableColumn<Employee, BigDecimal> colComm;
    @FXML
    private TableColumn<Employee, String> colDept;
    @FXML
    private Label statusLabel;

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

    @FXML
    private void onAdd() {
        openForm(null);
    }

    @FXML
    private void onEdit() {
        Employee selected = employeeTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("Нічого не вибрано", "Виберіть працівника в таблиці.");
            return;
        }
        openForm(selected);
    }

    @FXML
    private void onDelete() {
        Employee selected = employeeTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("Нічого не вибрано", "Виберіть працівника в таблиці.");
            return;
        }
        try {
            int subordinates = employeeDao.countSubordinates(selected.getEmpno());
            String message = "Видалити працівника " + selected + "?";
            if (subordinates > 0) {
                message += "\n\nУВАГА: разом із ним буде видалено всіх його підлеглих: "
                        + subordinates + " (каскадне видалення).";
            }
            if (!AlertUtil.confirm("Підтвердження видалення", message)) {
                return;
            }
            employeeDao.delete(selected.getEmpno());
            loadEmployees();
        } catch (SQLException e) {
            AlertUtil.showError("Помилка бази даних",
                    "Не вдалося видалити працівника:\n" + e.getMessage());
        }
    }

    /** Відкриває форму; employee = null означає додавання нового. */
    private void openForm(Employee employee) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("/view/employee_form.fxml"));
            Scene scene = new Scene(loader.load());
            EmployeeFormController controller = loader.getController();
            controller.setEmployee(employee);

            Stage dialog = new Stage();
            dialog.initOwner(employeeTable.getScene().getWindow());
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle(employee == null ? "Новий працівник" : "Редагування працівника");
            dialog.setScene(scene);
            dialog.setResizable(false);
            dialog.showAndWait();

            if (controller.isSaved()) {
                loadEmployees();
            }
        } catch (IOException e) {
            AlertUtil.showError("Помилка інтерфейсу",
                    "Не вдалося відкрити форму: " + e.getMessage());
        }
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