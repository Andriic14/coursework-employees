package com.course.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Вміст JSON-файлу: підрозділи й працівники.
 */
public class ExportData {

    private List<Department> departments = new ArrayList<>();
    private List<Employee> employees = new ArrayList<>();

    public ExportData() {
    }

    public ExportData(List<Department> departments, List<Employee> employees) {
        this.departments = departments;
        this.employees = employees;
    }

    public List<Department> getDepartments() {
        return departments;
    }

    public List<Employee> getEmployees() {
        return employees;
    }
}