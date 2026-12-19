package com.course.controller;
import com.course.App;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.io.IOException;
import com.course.db.DatabaseConnection;
import com.course.util.AlertUtil;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.sql.SQLException;

/**
 * Контролер вікна входу: читає параметри підключення і перевіряє їх.
 */
public class LoginController {

    @FXML private TextField hostField;
    @FXML private TextField portField;
    @FXML private TextField dbField;
    @FXML private TextField userField;
    @FXML private PasswordField passwordField;

    /** Викликається автоматично після завантаження FXML. */
    @FXML
    private void initialize() {
        hostField.setText("localhost");
        portField.setText("5432");
        dbField.setText("coursework_db");
        userField.setText("postgres");
    }

    @FXML
    private void onConnect() {
        String host = hostField.getText().trim();
        String db = dbField.getText().trim();
        String user = userField.getText().trim();
        String password = passwordField.getText();

        if (host.isEmpty() || db.isEmpty() || user.isEmpty()) {
            AlertUtil.showWarning("Невірні дані", "Заповніть сервер, базу даних і логін.");
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            AlertUtil.showWarning("Невірні дані", "Порт має бути числом від 1 до 65535.");
            return;
        }

        String url = "jdbc:postgresql://" + host + ":" + port + "/" + db;
        try {
            DatabaseConnection.configure(url, user, password);
            openMainWindow();
        } catch (SQLException e) {
            AlertUtil.showError("Помилка підключення", describe(e));
        } catch (IOException e) {
            AlertUtil.showError("Помилка інтерфейсу",
                "Не вдалося відкрити головне вікно: " + e.getMessage());
        }
    }

    /** Закриває вікно входу й відкриває головне вікно. */
    private void openMainWindow() throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/view/main.fxml"));
        Scene scene = new Scene(loader.load());

        Stage stage = (Stage) hostField.getScene().getWindow();
        stage.setScene(scene);
        stage.setTitle("Облік працівників");
        stage.setResizable(true);
        stage.centerOnScreen();
    }

    /** Перетворює технічну помилку JDBC на зрозуміле повідомлення. */
    private String describe(SQLException e) {
        String state = e.getSQLState();
        if ("28P01".equals(state) || "28000".equals(state)) {
            return "Невірний логін або пароль.";
        }
        if ("3D000".equals(state)) {
            return "Бази даних з такою назвою не існує.";
        }
        if ("08001".equals(state) || "08006".equals(state)) {
            return "Не вдалося з'єднатися із сервером. Перевірте, чи запущений PostgreSQL, "
                    + "а також адресу сервера та порт.";
        }
        return "Помилка бази даних: " + e.getMessage();
    }
}