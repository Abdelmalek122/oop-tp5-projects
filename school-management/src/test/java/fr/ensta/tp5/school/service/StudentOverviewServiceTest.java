package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.dao.CsvAttendanceDao;
import fr.ensta.tp5.school.dao.CsvGradeDao;
import fr.ensta.tp5.school.dao.CsvStudentDao;
import fr.ensta.tp5.school.model.AttendanceStatus;
import fr.ensta.tp5.school.model.Grade;
import fr.ensta.tp5.school.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentOverviewServiceTest {

    private static final LocalDate FIRST_DAY = LocalDate.of(2026, 9, 1);

    @TempDir
    Path tempDir;

    private StudentService students;
    private GradeService grades;
    private AttendanceService attendance;
    private StudentOverviewService overview;

    @BeforeEach
    void setUp() {
        students = new StudentService(new CsvStudentDao(tempDir.resolve("students.csv")));
        students.add("S01", "Yasmine", "Benali", LocalDate.of(2005, 3, 12), "yasmine@ensta.dz", "AI 1");
        students.add("S02", "Amine", "Kaci", LocalDate.of(2004, 8, 7), "amine@ensta.dz", "CP2");
        grades = new GradeService(new CsvGradeDao(tempDir.resolve("grades.csv")), students);
        attendance = new AttendanceService(new CsvAttendanceDao(tempDir.resolve("attendance.csv")), students);
        overview = new StudentOverviewService(students, grades, attendance);
    }

    @Test
    void selectedStudentReportCombinesGradesAndAttendanceInNewestFirstTimeline() {
        grades.add("S01", "Mathematics", 14, FIRST_DAY);
        grades.add("S01", "Physics", 8, FIRST_DAY.plusDays(1));
        grades.add("S02", "Mathematics", 20);
        attendance.add("S01", FIRST_DAY, AttendanceStatus.ABSENT, "Ill");
        attendance.add("S01", FIRST_DAY.plusDays(2), AttendanceStatus.LATE, "Bus");
        attendance.add("S02", FIRST_DAY, AttendanceStatus.PRESENT, "");

        StudentOverviewService.StudentReport report = overview.reportFor("S01", null, null);

        assertEquals("Yasmine Benali", report.student().getFullName());
        assertEquals(2, report.gradeCount());
        assertEquals(11.0, report.averageScore());
        assertEquals(14.0, report.subjectAverages().get("Mathematics"));
        assertEquals(8.0, report.subjectAverages().get("Physics"));
        assertEquals(2, report.attendanceCount());
        assertEquals(1, report.absentCount());
        assertEquals(1, report.lateCount());
        assertEquals(50.0, report.attendanceRatePercent());
        assertEquals(4, report.timeline().size());
        assertEquals(FIRST_DAY.plusDays(2), report.timeline().get(0).date());
        assertEquals(StudentOverviewService.EventKind.ATTENDANCE, report.timeline().get(0).kind());
        assertEquals(StudentOverviewService.EventKind.GRADE, report.timeline().get(1).kind());
        assertEquals(List.of("S01"), report.timeline().stream().map(event -> event.studentId()).distinct().toList());
    }

    @Test
    void dateRangeIsInclusiveAndFiltersStatisticsAndTimelineTogether() {
        grades.add("S01", "Mathematics", 12, FIRST_DAY);
        grades.add("S01", "Mathematics", 18, FIRST_DAY.plusDays(2));
        attendance.add("S01", FIRST_DAY, AttendanceStatus.PRESENT, "");
        attendance.add("S01", FIRST_DAY.plusDays(1), AttendanceStatus.EXCUSED, "Clinic");
        attendance.add("S01", FIRST_DAY.plusDays(2), AttendanceStatus.ABSENT, "");

        StudentOverviewService.StudentReport report = overview.reportFor(
                "S01", FIRST_DAY.plusDays(1), FIRST_DAY.plusDays(2));

        assertEquals(1, report.gradeCount());
        assertEquals(18.0, report.averageScore());
        assertEquals(2, report.attendanceCount());
        assertEquals(1, report.excusedCount());
        assertEquals(1, report.absentCount());
        assertEquals(0.0, report.attendanceRatePercent());
        assertEquals(3, report.timeline().size());
        assertTrue(report.timeline().stream().allMatch(event ->
                !event.date().isBefore(FIRST_DAY.plusDays(1)) && !event.date().isAfter(FIRST_DAY.plusDays(2))));
    }

    @Test
    void emptyReportHasNoMisleadingAveragesAndOtherStudentDataIsExcluded() {
        grades.add("S02", "Mathematics", 20);
        attendance.add("S02", FIRST_DAY, AttendanceStatus.PRESENT, "");

        StudentOverviewService.StudentReport report = overview.reportFor("S01", null, null);

        assertEquals(0, report.gradeCount());
        assertTrue(Double.isNaN(report.averageScore()));
        assertTrue(report.subjectAverages().isEmpty());
        assertEquals(0, report.attendanceCount());
        assertTrue(Double.isNaN(report.attendanceRatePercent()));
        assertTrue(report.timeline().isEmpty());
        assertFalse(report.isPassing());
    }

    @Test
    void rejectsUnknownStudentAndReversedDateRange() {
        assertEquals("Student not found: S99", org.junit.jupiter.api.Assertions.assertThrows(
                ValidationException.class, () -> overview.reportFor("S99", null, null)).getMessage());
        assertEquals("Start date must be on or before end date.", org.junit.jupiter.api.Assertions.assertThrows(
                ValidationException.class, () -> overview.reportFor("S01", FIRST_DAY.plusDays(1), FIRST_DAY)).getMessage());
    }

    @Test
    void legacyUndatedMarksRemainVisibleWithoutRangeButDoNotLeakIntoDateFilteredReports() {
        CsvGradeDao legacyDao = new CsvGradeDao(tempDir.resolve("legacy-grades.csv"));
        legacyDao.save(List.of(new Grade("G001", "S01", "Legacy subject", 13)));
        GradeService legacyGrades = new GradeService(legacyDao, students);
        StudentOverviewService legacyOverview = new StudentOverviewService(students, legacyGrades, attendance);

        StudentOverviewService.StudentReport allHistory = legacyOverview.reportFor("S01", null, null);
        StudentOverviewService.StudentReport filtered = legacyOverview.reportFor("S01", FIRST_DAY, FIRST_DAY.plusDays(1));

        assertEquals(1, allHistory.gradeCount());
        assertEquals(null, allHistory.timeline().get(0).date());
        assertEquals(0, filtered.gradeCount());
        assertTrue(filtered.timeline().isEmpty());
    }
}
