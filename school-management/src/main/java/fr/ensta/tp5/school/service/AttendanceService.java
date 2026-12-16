package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.dao.AttendanceDao;
import fr.ensta.tp5.school.model.Attendance;
import fr.ensta.tp5.school.model.AttendanceStatus;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class AttendanceService {

    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final AttendanceDao dao;
    private final StudentService studentService;
    private final ObservableList<Attendance> entries = FXCollections.observableArrayList();
    private final ObservableList<Attendance> readOnlyEntries = FXCollections.unmodifiableObservableList(entries);

    public AttendanceService(AttendanceDao dao, StudentService studentService) {
        this.dao = Objects.requireNonNull(dao, "dao");
        this.studentService = Objects.requireNonNull(studentService, "studentService");
        entries.setAll(dao.load().stream()
                .filter(entry -> studentService.exists(entry.getStudentId()))
                .toList());
    }

    public ObservableList<Attendance> getEntries() {
        return readOnlyEntries;
    }

    public Optional<Attendance> findById(String id) {
        String key = clean(id);
        return entries.stream().filter(entry -> entry.getId().equals(key)).findFirst();
    }

    public Attendance add(String studentId, LocalDate date, AttendanceStatus status, String note) {
        String cleanStudentId = clean(studentId);
        validate(cleanStudentId, date, status, note);
        if (existsForStudentAndDate(cleanStudentId, date, null)) {
            throw duplicate(cleanStudentId, date);
        }
        Attendance entry = new Attendance(nextId(), cleanStudentId, date, status, clean(note));
        entries.add(entry);
        save();
        return entry;
    }

    public void update(String id, LocalDate date, AttendanceStatus status, String note) {
        String key = clean(id);
        Attendance entry = findById(key)
                .orElseThrow(() -> new ValidationException("Attendance not found: " + key));
        validate(entry.getStudentId(), date, status, note);
        if (existsForStudentAndDate(entry.getStudentId(), date, entry)) {
            throw duplicate(entry.getStudentId(), date);
        }
        entry.setDate(date);
        entry.setStatus(status);
        entry.setNote(clean(note));
        save();
    }

    public void delete(String id) {
        String key = clean(id);
        Attendance entry = findById(key)
                .orElseThrow(() -> new ValidationException("Attendance not found: " + key));
        entries.remove(entry);
        save();
    }

    public int deleteByStudent(String studentId) {
        String key = clean(studentId);
        if (key.isEmpty()) {
            return 0;
        }
        List<Attendance> removed = entries.stream()
                .filter(entry -> entry.getStudentId().equals(key))
                .toList();
        if (removed.isEmpty()) {
            return 0;
        }
        entries.removeAll(removed);
        save();
        return removed.size();
    }

    public DailySummary summaryFor(LocalDate date) {
        Objects.requireNonNull(date, "date");
        int present = 0;
        int absent = 0;
        int late = 0;
        int excused = 0;
        for (Attendance entry : entries) {
            if (!date.equals(entry.getDate())) {
                continue;
            }
            switch (entry.getStatus()) {
                case PRESENT -> present++;
                case ABSENT -> absent++;
                case LATE -> late++;
                case EXCUSED -> excused++;
            }
        }
        return new DailySummary(present + absent + late + excused, present, absent, late, excused);
    }

    private String nextId() {
        int highest = 0;
        for (Attendance entry : entries) {
            String id = entry.getId();
            if (id.matches("A\\d+")) {
                try {
                    highest = Math.max(highest, Integer.parseInt(id.substring(1)));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return "A" + String.format(java.util.Locale.ROOT, "%03d", highest + 1);
    }

    private boolean existsForStudentAndDate(String studentId, LocalDate date, Attendance ignored) {
        return entries.stream().anyMatch(entry -> entry != ignored
                && entry.getStudentId().equals(studentId) && entry.getDate().equals(date));
    }

    private void validate(String studentId, LocalDate date, AttendanceStatus status, String note) {
        if (studentId.isEmpty()) {
            throw new ValidationException("Student is required.");
        }
        if (!studentService.exists(studentId)) {
            throw new ValidationException("Student not found: " + studentId);
        }
        if (date == null) {
            throw new ValidationException("Attendance date is required.");
        }
        if (status == null) {
            throw new ValidationException("Attendance status is required.");
        }
        if (note != null && note.trim().length() > 200) {
            throw new ValidationException("Attendance note must be 200 characters or fewer.");
        }
    }

    private ValidationException duplicate(String studentId, LocalDate date) {
        return new ValidationException("Attendance already exists for " + studentId + " on "
                + DISPLAY_DATE.format(date) + ".");
    }

    private void save() {
        dao.save(new ArrayList<>(entries));
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    public record DailySummary(int total, int present, int absent, int late, int excused) {
        public int attendanceRatePercent() {
            if (total == 0) {
                return 0;
            }
            return BigDecimal.valueOf(present + late)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(total), 0, RoundingMode.HALF_UP)
                    .intValueExact();
        }
    }
}
