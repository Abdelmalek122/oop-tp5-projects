package fr.ensta.tp5.school.dao;

import fr.ensta.tp5.school.model.Student;
import fr.ensta.tp5.school.service.StudentService;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Stores students in a CSV file with columns id, firstName, lastName, dateOfBirth, email, classLevel. */
public class CsvStudentDao implements StudentDao {

    public static final List<String> HEADER =
            List.of("id", "firstName", "lastName", "dateOfBirth", "email", "classLevel");

    private final Path file;

    public CsvStudentDao(Path file) {
        this.file = file;
    }

    @Override
    public List<Student> load() {
        List<Student> students = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        for (List<String> row : CsvFile.readTable(file, HEADER)) {
            String id = row.get(0).trim();
            String classLevel = row.get(5).trim();
            if (id.isEmpty() || seenIds.contains(id) || !StudentService.LEVELS.contains(classLevel)) {
                continue;
            }
            LocalDate dateOfBirth;
            try {
                dateOfBirth = LocalDate.parse(row.get(3).trim());
            } catch (DateTimeParseException e) {
                continue; // corrupt row: unreadable date
            }
            students.add(new Student(id, row.get(1), row.get(2), dateOfBirth, row.get(4), classLevel));
            seenIds.add(id);
        }
        return students;
    }

    @Override
    public void save(List<Student> students) {
        List<List<String>> rows = new ArrayList<>();
        for (Student student : students) {
            rows.add(List.of(
                    safe(student.getId()),
                    safe(student.getFirstName()),
                    safe(student.getLastName()),
                    student.getDateOfBirth() == null ? "" : student.getDateOfBirth().toString(),
                    safe(student.getEmail()),
                    safe(student.getClassLevel())));
        }
        CsvFile.write(file, HEADER, rows);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
