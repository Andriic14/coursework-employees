package com.course.controller;

import com.course.dao.EmployeeDao;
import com.course.model.Employee;
import com.course.util.AlertUtil;
import com.course.App;
import com.course.dao.DepartmentDao;
import com.course.model.Department;
import com.course.util.Validator;
import com.course.model.ExportData;
import com.course.service.ImportException;
import com.course.service.TransferService;
import javafx.stage.FileChooser;
import java.io.File;
import java.util.stream.Collectors;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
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

    private static final String SORT_ASC = "Від старіших до новіших";
    private static final String SORT_DESC = "Від новіших до старіших";

    private final DepartmentDao departmentDao = new DepartmentDao();
    private final TransferService transferService = new TransferService();

    @FXML
    private TextField jobSearchField;
    @FXML
    private ComboBox<Department> deptFilterCombo;
    @FXML
    private ComboBox<String> sortCombo;
    @FXML
    private TextField yearsField;
    @FXML
    private TextField percentField;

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
        sortCombo.getItems().addAll(SORT_ASC, SORT_DESC);
        sortCombo.setValue(SORT_ASC);
        loadDepartmentsForFilter();
        deptFilterCombo.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(Department item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Усі підрозділи" : item.getDname());
            }
        });
        deptFilterCombo.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(Department item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : (item == null ? "Усі підрозділи" : item.getDname()));
            }
        });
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

    @FXML
    private void onExport() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Експорт у JSON");
        chooser.setInitialFileName("employees.json");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON (*.json)", "*.json"));
        File file = chooser.showSaveDialog(employeeTable.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            ExportData data = transferService.exportToFile(file.toPath());
            AlertUtil.showInfo("Експорт", "Файл збережено:\n" + file.getAbsolutePath()
                    + "\n\nПідрозділів: " + data.getDepartments().size()
                    + "\nПрацівників: " + data.getEmployees().size());
        } catch (IOException e) {
            AlertUtil.showError("Помилка файлу", "Не вдалося записати файл:\n" + e.getMessage());
        } catch (SQLException e) {
            AlertUtil.showError("Помилка бази даних",
                    "Не вдалося прочитати дані:\n" + e.getMessage());
        }
    }

    @FXML
    private void onImport() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Імпорт з JSON");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON (*.json)", "*.json"));
        File file = chooser.showOpenDialog(employeeTable.getScene().getWindow());
        if (file == null) {
            return;
        }
        if (!AlertUtil.confirm("Підтвердження імпорту",
                "Записи з номерами, що вже є в базі, будуть оновлені, нові будуть додані.\n"
                        + "Нічого не видаляється. Продовжити?")) {
            return;
        }
        try {
            ExportData data = transferService.importFromFile(file.toPath());
            loadDepartmentsForFilter();
            loadEmployees();
            AlertUtil.showInfo("Імпорт", "Імпорт завершено.\n\nПідрозділів: "
                    + data.getDepartments().size()
                    + "\nПрацівників: " + data.getEmployees().size());
        } catch (ImportException e) {
            AlertUtil.showError("Помилка імпорту", e.getMessage());
        } catch (IOException e) {
            AlertUtil.showError("Помилка файлу", "Не вдалося прочитати файл:\n" + e.getMessage());
        } catch (SQLException e) {
            AlertUtil.showError("Помилка бази даних", describeImportError(e));
        }
    }

    private String describeImportError(SQLException e) {
        String suffix = "\n\nІмпорт скасовано, зміни в базі не внесено.";
        return switch (e.getSQLState() == null ? "" : e.getSQLState()) {
            case "23503" -> "Файл посилається на неіснуючий підрозділ або керівника." + suffix;
            case "23505" -> "Порушено унікальність, наприклад, назва підрозділу вже "
                    + "використовується іншим підрозділом." + suffix;
            default -> e.getMessage() + suffix;
        };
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

    /**
     * Завантажує працівників із бази з урахуванням пошуку, фільтра й сортування.
     */
    private void loadEmployees() {
        try {
            Department dept = deptFilterCombo.getValue();
            Integer deptno = dept == null ? null : dept.getDeptno();
            boolean asc = !SORT_DESC.equals(sortCombo.getValue());

            List<Employee> list = employeeDao.search(jobSearchField.getText(), deptno, asc);
            employees.setAll(list);
            statusLabel.setText("Знайдено працівників: " + list.size());
        } catch (SQLException e) {
            AlertUtil.showError("Помилка бази даних",
                    "Не вдалося завантажити працівників:\n" + e.getMessage());
        }
    }

    private void loadDepartmentsForFilter() {
        try {
            Department previous = deptFilterCombo.getValue();
            deptFilterCombo.getItems().clear();
            deptFilterCombo.getItems().add(null); // порожній пункт = усі підрозділи
            deptFilterCombo.getItems().addAll(departmentDao.findAll());
            deptFilterCombo.setValue(deptFilterCombo.getItems().contains(previous) ? previous : null);
        } catch (SQLException e) {
            AlertUtil.showError("Помилка бази даних",
                    "Не вдалося завантажити підрозділи:\n" + e.getMessage());
        }
    }

    @FXML
    private void onApplyFilters() {
        loadEmployees();
    }

    @FXML
    private void onResetFilters() {
        jobSearchField.clear();
        deptFilterCombo.setValue(null);
        sortCombo.setValue(SORT_ASC);
        loadEmployees();
    }

    @FXML
    private void onRaiseSalary() {
        String error = Validator.checkYears(yearsField.getText());
        if (error == null) {
            error = Validator.checkPercent(percentField.getText());
        }
        if (error != null) {
            AlertUtil.showWarning("Невірні дані", error);
            return;
        }

        int years = Validator.parseInt(yearsField.getText());
        BigDecimal percent = Validator.parseDecimal(percentField.getText());

        try {
            int affected = employeeDao.countWithTenure(years);
            if (affected == 0) {
                AlertUtil.showInfo("Підвищення зарплати",
                        "Немає працівників зі стажем від " + years + " р.");
                return;
            }
            String message = "Підвищити зарплату на " + percent.stripTrailingZeros().toPlainString()
                    + "% працівникам зі стажем від " + years + " р.?\n\n"
                    + "Буде оновлено працівників: " + affected;
            if (!AlertUtil.confirm("Підтвердження", message)) {
                return;
            }
            int updated = employeeDao.raiseSalaryByTenure(years, percent);
            loadEmployees();
            AlertUtil.showInfo("Підвищення зарплати", "Оновлено працівників: " + updated);
        } catch (SQLException e) {
            if ("22003".equals(e.getSQLState())) {
                AlertUtil.showError("Помилка бази даних",
                        "Нова зарплата перевищила допустиму межу 99999.99. "
                                + "Жодних змін не внесено. Спробуйте менший відсоток.");
            } else {
                AlertUtil.showError("Помилка бази даних",
                        "Не вдалося оновити зарплати:\n" + e.getMessage());
            }
        }
    }

    @FXML
    private void onLongestServing() {
        Department dept = deptFilterCombo.getValue();
        if (dept == null) {
            AlertUtil.showWarning("Підрозділ не вибрано",
                    "Виберіть підрозділ у списку «Підрозділ» вгорі.");
            return;
        }
        try {
            List<Employee> list = employeeDao.findLongestServing(dept.getDeptno());
            if (list.isEmpty()) {
                AlertUtil.showInfo("Найбільший стаж",
                        "У підрозділі " + dept.getDname() + " немає працівників.");
                return;
            }
            String names = list.stream()
                    .map(e -> e.getEname() + " (прийнято " + e.getHiredate()
                            + ", стаж " + e.getYearsOfService() + " р.)")
                    .collect(Collectors.joining("\n"));
            AlertUtil.showInfo("Найбільший стаж у підрозділі " + dept.getDname(), names);

            // Виділяємо цього працівника в таблиці, якщо він є в поточному списку
            employeeTable.getItems().stream()
                    .filter(e -> e.equals(list.get(0)))
                    .findFirst()
                    .ifPresent(e -> {
                        employeeTable.getSelectionModel().select(e);
                        employeeTable.scrollTo(e);
                    });
        } catch (SQLException e) {
            AlertUtil.showError("Помилка бази даних",
                    "Не вдалося визначити працівника:\n" + e.getMessage());
        }
    }
}