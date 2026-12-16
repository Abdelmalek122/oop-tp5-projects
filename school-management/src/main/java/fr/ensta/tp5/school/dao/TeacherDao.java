package fr.ensta.tp5.school.dao;

import fr.ensta.tp5.school.model.Teacher;

import java.util.List;

/** Persistence boundary for teachers. */
public interface TeacherDao {

    List<Teacher> load();

    void save(List<Teacher> teachers);
}
