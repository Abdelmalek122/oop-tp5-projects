package fr.ensta.tp5.school.dao;

import fr.ensta.tp5.school.model.Teacher;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Stores teachers in a CSV file with columns id, name, subject, email, phone. */
public class CsvTeacherDao implements TeacherDao {

    public static final List<String> HEADER = List.of("id", "name", "subject", "email", "phone");

    private final Path file;

    public CsvTeacherDao(Path file) {
        this.file = file;
    }

    @Override
    public List<Teacher> load() {
        List<Teacher> teachers = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        for (List<String> row : CsvFile.readTable(file, HEADER)) {
            String id = row.get(0).trim();
            if (id.isEmpty() || seenIds.contains(id)) {
                continue;
            }
            teachers.add(new Teacher(id, row.get(1), row.get(2), row.get(3), row.get(4)));
            seenIds.add(id);
        }
        return teachers;
    }

    @Override
    public void save(List<Teacher> teachers) {
        List<List<String>> rows = new ArrayList<>();
        for (Teacher teacher : teachers) {
            rows.add(List.of(
                    safe(teacher.getId()),
                    safe(teacher.getName()),
                    safe(teacher.getSubject()),
                    safe(teacher.getEmail()),
                    safe(teacher.getPhone())));
        }
        CsvFile.write(file, HEADER, rows);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
