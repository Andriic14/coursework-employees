package com.course.util;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Правила перевірки введених користувачем даних.
 * Межі відповідають типам колонок у базі даних.
 */
public final class Validator {

    private Validator() {
    }

    /** empno: numeric(4), тобто 1..9999. */
    public static String checkEmpno(String text) {
        Integer n = parseInt(text);
        if (n == null)
            return "Номер працівника має бути цілим числом.";
        if (n < 1 || n > 9999)
            return "Номер працівника має бути від 1 до 9999.";
        return null;
    }

    /** ename: varchar(20), обов'язкове. */
    public static String checkName(String text) {
        if (text == null || text.isBlank())
            return "Ім'я не може бути порожнім.";
        if (text.trim().length() > 20)
            return "Ім'я має містити не більше 20 символів.";
        return null;
    }

    /** job: varchar(9), обов'язкове. */
    public static String checkJob(String text) {
        if (text == null || text.isBlank())
            return "Посада не може бути порожньою.";
        if (text.trim().length() > 9)
            return "Посада має містити не більше 9 символів.";
        return null;
    }

    /** mgr: необов'язкове, numeric(4). */
    public static String checkMgr(String text) {
        if (text == null || text.isBlank())
            return null;
        Integer n = parseInt(text);
        if (n == null || n < 1 || n > 9999)
            return "Номер керівника має бути числом від 1 до 9999.";
        return null;
    }

    /** Дата обов'язкова і не може бути в майбутньому. */
    public static String checkHiredate(LocalDate date) {
        if (date == null)
            return "Оберіть дату прийняття на роботу.";
        if (date.isAfter(LocalDate.now()))
            return "Дата прийняття не може бути в майбутньому.";
        return null;
    }

    /** sal: numeric(7,2), обов'язкова, більша за 0. */
    public static String checkSalary(String text) {
        BigDecimal v = parseDecimal(text);
        if (v == null)
            return "Зарплата має бути числом.";
        if (v.signum() <= 0)
            return "Зарплата має бути більшою за 0.";
        if (v.compareTo(new BigDecimal("99999.99")) > 0)
            return "Зарплата не може перевищувати 99999.99.";
        if (v.scale() > 2)
            return "Зарплата може мати не більше двох знаків після коми.";
        return null;
    }

    /** comm: необов'язкові, numeric(7,2), не від'ємні. */
    public static String checkCommission(String text) {
        if (text == null || text.isBlank())
            return null;
        BigDecimal v = parseDecimal(text);
        if (v == null)
            return "Комісійні мають бути числом.";
        if (v.signum() < 0)
            return "Комісійні не можуть бути від'ємними.";
        if (v.compareTo(new BigDecimal("99999.99")) > 0)
            return "Комісійні не можуть перевищувати 99999.99.";
        if (v.scale() > 2)
            return "Комісійні можуть мати не більше двох знаків після коми.";
        return null;
    }

    /** Стаж у роках: ціле число від 0 до 100. */
    public static String checkYears(String text) {
        Integer n = parseInt(text);
        if (n == null)
            return "Стаж має бути цілим числом років.";
        if (n < 0 || n > 100)
            return "Стаж має бути від 0 до 100 років.";
        return null;
    }

    /** Відсоток підвищення: більший за 0 і не більший за 100. */
    public static String checkPercent(String text) {
        BigDecimal v = parseDecimal(text);
        if (v == null)
            return "Відсоток має бути числом.";
        if (v.signum() <= 0)
            return "Відсоток має бути більшим за 0.";
        if (v.compareTo(new BigDecimal("100")) > 0)
            return "Відсоток не може перевищувати 100.";
        if (v.scale() > 2)
            return "Відсоток може мати не більше двох знаків після коми.";
        return null;
    }

    public static Integer parseInt(String text) {
        try {
            return Integer.valueOf(text.trim());
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }

    /** Приймає і крапку, і кому як роздільник. */
    public static BigDecimal parseDecimal(String text) {
        try {
            return new BigDecimal(text.trim().replace(',', '.'));
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }
}