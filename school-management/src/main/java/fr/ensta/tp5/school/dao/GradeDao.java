package fr.ensta.tp5.school.dao;

import fr.ensta.tp5.school.model.Grade;

import java.util.List;

/** Persistence boundary for grades. */
public interface GradeDao {

    List<Grade> load();

    void save(List<Grade> grades);
}
