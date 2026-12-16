package fr.ensta.tp5.school.dao;

import fr.ensta.tp5.school.model.Attendance;
import fr.ensta.tp5.school.model.AttendanceStatus;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CsvAttendanceDao implements AttendanceDao {

    public static final List<String> HEADER = List.of("id", "studentId", "date", "status", "note");

    private final Path file;

    public CsvAttendanceDao(Path file) {
        this.file = file;
    }

    @Override
    public List<Attendance> load() {
        List<Attendance> entries = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        Set<String> seenStudentDates = new HashSet<>();
        for (List<String> row : CsvFile.readTable(file, HEADER)) {
            String id = row.get(0).trim();
            String studentId = row.get(1).trim();
            if (id.isEmpty() || studentId.isEmpty() || seenIds.contains(id)) {
                continue;
            }
            LocalDate date;
            AttendanceStatus status;
            try {
                date = LocalDate.parse(row.get(2).trim());
                status = AttendanceStatus.valueOf(row.get(3).trim());
            } catch (DateTimeParseException | IllegalArgumentException ex) {
                continue;
            }
            String key = studentId + "\u0000" + date;
            if (seenStudentDates.contains(key)) {
                continue;
            }
            entries.add(new Attendance(id, studentId, date, status, row.get(4)));
            seenIds.add(id);
            seenStudentDates.add(key);
        }
        return entries;
    }

    @Override
    public void save(List<Attendance> entries) {
        List<List<String>> rows = new ArrayList<>();
        for (Attendance entry : entries) {
            rows.add(List.of(safe(entry.getId()), safe(entry.getStudentId()), entry.getDate().toString(),
                    entry.getStatus().name(), safe(entry.getNote())));
        }
        CsvFile.write(file, HEADER, rows);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
