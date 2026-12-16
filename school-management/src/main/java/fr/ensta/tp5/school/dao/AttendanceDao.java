package fr.ensta.tp5.school.dao;

import fr.ensta.tp5.school.model.Attendance;

import java.util.List;

public interface AttendanceDao {
    List<Attendance> load();

    void save(List<Attendance> entries);
}
