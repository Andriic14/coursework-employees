# Курсова робота: облік працівників

Десктопний застосунок на Java з графічним інтерфейсом JavaFX для роботи з базою даних PostgreSQL (таблиці `dept` і `emp`).

## Можливості

- підключення до PostgreSQL за логіном і паролем;
- перегляд, додавання, редагування й видалення працівників;
- перевірка введених даних, обробка помилок;
- пошук працівників за посадою;
- фільтрація за підрозділом;
- сортування за датою прийняття на роботу;
- підвищення зарплати за стажем на заданий відсоток;
- визначення працівника з найбільшим стажем у підрозділі;
- експорт і імпорт підрозділів та працівників у JSON.

## Технології

Java 25, Maven, JavaFX, JDBC (PostgreSQL Driver), Gson.

## Структура проєкту

    src/main/java/com/course/
        model/        Department, Employee, ExportData
        db/           DatabaseConnection, JdbcUtil
        dao/          DepartmentDao, EmployeeDao
        service/      TransferService, ImportException
        controller/   LoginController, MainController, EmployeeFormController
        util/         Validator, AlertUtil
        App.java
    src/main/resources/view/   FXML-розмітка вікон
    db/init.sql                скрипт створення таблиць і початкових даних
    data/import_demo.json      приклад файлу для імпорту

## Запуск

1. Встановити JDK 25, Maven і PostgreSQL.
2. Створити базу й заповнити її:

       psql -U postgres -h localhost -c "CREATE DATABASE coursework_db ENCODING 'UTF8';"
       psql -U postgres -h localhost -d coursework_db -f db/init.sql

3. Запустити застосунок:

       mvn javafx:run

4. У вікні входу ввести логін і пароль користувача PostgreSQL (за замовчуванням база `coursework_db`, порт 5432).

## Демонстрація імпорту

Видалити в застосунку працівника KING (каскадно видаляться підлеглі) та імпортувати `data/import_demo.json`. Для повернення початкових даних повторно виконати `db/init.sql`.