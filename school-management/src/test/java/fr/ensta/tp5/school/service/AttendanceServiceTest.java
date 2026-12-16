package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.dao.CsvAttendanceDao;
import fr.ensta.tp5.school.model.Attendance;
import fr.ensta.tp5.school.model.AttendanceStatus;
import fr.ensta.tp5.school.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttendanceServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 14);

    @TempDir
    Path tempDir;

    private AttendanceService service;

    @BeforeEach
    void setUp() {
        StudentService students = new StudentService(new fr.ensta.tp5.school.dao.CsvStudentDao(tempDir.resolve("students.csv")));
        students.add("S01", "Yasmine", "Benali", LocalDate.of(2005, 3, 12), "yasmine@ensta.dz", "CP1");
        students.add("S02", "Amine", "Kaci", LocalDate.of(2004, 8, 7), "amine@ensta.dz", "AI 1");
        service = new AttendanceService(new CsvAttendanceDao(tempDir.resolve("attendance.csv")), students);
    }

    @Test
    void recordsAndReloadsDatedAttendance() {
        Attendance entry = service.add("S01", DAY, AttendanceStatus.PRESENT, "On time");

        assertEquals("A001", entry.getId());
        assertEquals(DAY, entry.getDate());
        assertEquals(1, service.getEntries().size());
        AttendanceService reloaded = new AttendanceService(
                new CsvAttendanceDao(tempDir.resolve("attendance.csv")),
                new StudentService(new fr.ensta.tp5.school.dao.CsvStudentDao(tempDir.resolve("students.csv"))));
        assertEquals("On time", reloaded.getEntries().get(0).getNote());
        assertEquals(AttendanceStatus.PRESENT, reloaded.getEntries().get(0).getStatus());
    }

    @Test
    void allowsOnlyOneEntryPerStudentAndDate() {
        service.add("S01", DAY, AttendanceStatus.PRESENT, "");

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.add("S01", DAY, AttendanceStatus.ABSENT, ""));

        assertEquals("Attendance already exists for S01 on 14/12/2026.", error.getMessage());
        assertEquals(1, service.getEntries().size());
    }

    @Test
    void validatesStudentDateStatusAndNote() {
        assertEquals("Student is required.", assertThrows(ValidationException.class,
                () -> service.add(" ", DAY, AttendanceStatus.PRESENT, "")).getMessage());
        assertEquals("Student not found: S99", assertThrows(ValidationException.class,
                () -> service.add("S99", DAY, AttendanceStatus.PRESENT, "")).getMessage());
        assertEquals("Attendance date is required.", assertThrows(ValidationException.class,
                () -> service.add("S01", null, AttendanceStatus.PRESENT, "")).getMessage());
        assertEquals("Attendance status is required.", assertThrows(ValidationException.class,
                () -> service.add("S01", DAY, null, "")).getMessage());
        assertEquals("Attendance note must be 200 characters or fewer.", assertThrows(ValidationException.class,
                () -> service.add("S01", DAY, AttendanceStatus.PRESENT, "x".repeat(201))).getMessage());
    }

    @Test
    void updatesEntryAndPreventsDuplicateOnNewDate() {
        Attendance entry = service.add("S01", DAY, AttendanceStatus.ABSENT, "Bus delay");
        service.add("S02", DAY, AttendanceStatus.PRESENT, "");

        service.update(entry.getId(), LocalDate.of(2026, 12, 15), AttendanceStatus.LATE, "Arrived late");

        assertEquals(LocalDate.of(2026, 12, 15), entry.getDate());
        assertEquals(AttendanceStatus.LATE, entry.getStatus());
        assertEquals("Arrived late", entry.getNote());
        assertTrue(service.findById(entry.getId()).isPresent());
    }

    @Test
    void updateCannotCreateDuplicateStudentDateEntry() {
        Attendance first = service.add("S01", DAY, AttendanceStatus.PRESENT, "");
        service.add("S01", DAY.plusDays(1), AttendanceStatus.ABSENT, "");

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.update("A002", DAY, AttendanceStatus.LATE, ""));

        assertEquals("Attendance already exists for S01 on 14/12/2026.", error.getMessage());
        assertEquals(DAY.plusDays(1), service.findById("A002").orElseThrow().getDate());
        assertEquals(AttendanceStatus.PRESENT, first.getStatus());
    }

    @Test
    void dailySummaryCountsStatusesAndRateIncludesLateAsPresent() {
        service.add("S01", DAY, AttendanceStatus.PRESENT, "");
        service.add("S02", DAY, AttendanceStatus.LATE, "");
        service.add("S01", DAY.plusDays(1), AttendanceStatus.ABSENT, "");

        AttendanceService.DailySummary summary = service.summaryFor(DAY);

        assertEquals(2, summary.total());
        assertEquals(1, summary.present());
        assertEquals(0, summary.absent());
        assertEquals(1, summary.late());
        assertEquals(0, summary.excused());
        assertEquals(100, summary.attendanceRatePercent());
    }

    @Test
    void deletingStudentRemovesTheirAttendanceAndPersists() {
        service.add("S01", DAY, AttendanceStatus.ABSENT, "");
        service.add("S02", DAY, AttendanceStatus.PRESENT, "");

        assertEquals(1, service.deleteByStudent("S01"));
        assertEquals(List.of("S02"), service.getEntries().stream().map(Attendance::getStudentId).toList());
        assertFalse(service.findById("A001").isPresent());
    }
}
