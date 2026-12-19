package com.course.model;

import java.util.Objects;

/**
 * Підрозділ (відповідає таблиці dept).
 */
public class Department {

    private int deptno;
    private String dname;
    private String loc;

    public Department() {
    }

    public Department(int deptno, String dname, String loc) {
        this.deptno = deptno;
        this.dname = dname;
        this.loc = loc;
    }

    public int getDeptno() {
        return deptno;
    }

    public void setDeptno(int deptno) {
        this.deptno = deptno;
    }

    public String getDname() {
        return dname;
    }

    public void setDname(String dname) {
        this.dname = dname;
    }

    public String getLoc() {
        return loc;
    }

    public void setLoc(String loc) {
        this.loc = loc;
    }

    /** Текст, який показують ComboBox та інші списки. */
    @Override
    public String toString() {
        return dname;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Department other)) return false;
        return deptno == other.deptno;
    }

    @Override
    public int hashCode() {
        return Objects.hash(deptno);
    }
}
