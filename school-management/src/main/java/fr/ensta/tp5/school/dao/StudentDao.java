package fr.ensta.tp5.school.dao;

import fr.ensta.tp5.school.model.Student;

import java.util.List;

/** Persistence boundary for students, kept behind an interface so services can be tested. */
public interface StudentDao {

    List<Student> load();

    void save(List<Student> students);
}
