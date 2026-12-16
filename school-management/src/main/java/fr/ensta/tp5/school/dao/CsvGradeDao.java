package fr.ensta.tp5.school.dao;

import fr.ensta.tp5.school.model.Grade;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

    /** Stores grades in a CSV file; older four-column files remain supported. */
public class CsvGradeDao implements GradeDao {

    public static final List<String> LEGACY_HEADER = List.of("id", "studentId", "subject", "score");
    public static final List<String> HEADER = List.of("id", "studentId", "subject", "score", "recordedOn");

    private final Path file;

    public CsvGradeDao(Path file) {
        this.file = file;
    }

    @Override
    public List<Grade> load() {
        List<Grade> grades = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        List<List<String>> rows = CsvFile.read(file);
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            List<String> row = rows.get(rowIndex);
            if (rowIndex == 0 && (row.equals(HEADER) || row.equals(LEGACY_HEADER))) {
                continue;
            }
            if (row.size() != HEADER.size() && row.size() != LEGACY_HEADER.size()) {
                continue;
            }
            String id = row.get(0).trim();
            String studentId = row.get(1).trim();
            if (id.isEmpty() || studentId.isEmpty() || seenIds.contains(id)) {
                continue;
            }
            double score;
            try {
                score = Double.parseDouble(row.get(3).trim());
            } catch (NumberFormatException e) {
                continue; // corrupt row: unreadable score
            }
            if (!Double.isFinite(score) || score < 0.0 || score > 20.0) {
                continue; // corrupt row: score outside the 0..20 scale
            }
            LocalDate recordedOn = null;
            if (row.size() == HEADER.size() && !row.get(4).trim().isEmpty()) {
                try {
                    recordedOn = LocalDate.parse(row.get(4).trim());
                } catch (DateTimeParseException ex) {
                    continue;
                }
            }
            grades.add(new Grade(id, studentId, row.get(2), score, recordedOn));
            seenIds.add(id);
        }
        return grades;
    }

    @Override
    public void save(List<Grade> grades) {
        List<List<String>> rows = new ArrayList<>();
        for (Grade grade : grades) {
            rows.add(List.of(grade.getId(), safe(grade.getStudentId()), safe(grade.getSubject()),
                    Double.toString(grade.getScore()), grade.getRecordedOn() == null ? "" : grade.getRecordedOn().toString()));
        }
        CsvFile.write(file, HEADER, rows);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
