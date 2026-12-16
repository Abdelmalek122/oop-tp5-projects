package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.model.Attendance;
import fr.ensta.tp5.school.model.Grade;
import fr.ensta.tp5.school.model.Student;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class StudentOverviewService {

    private final StudentService students;
    private final GradeService grades;
    private final AttendanceService attendance;

    public StudentOverviewService(StudentService students, GradeService grades, AttendanceService attendance) {
        this.students = Objects.requireNonNull(students, "students");
        this.grades = Objects.requireNonNull(grades, "grades");
        this.attendance = Objects.requireNonNull(attendance, "attendance");
    }

    public StudentReport reportFor(String studentId, LocalDate fromInclusive, LocalDate throughInclusive) {
        String key = studentId == null ? "" : studentId.trim();
        Student student = students.findById(key)
                .orElseThrow(() -> new ValidationException("Student not found: " + key));
        if (fromInclusive != null && throughInclusive != null && fromInclusive.isAfter(throughInclusive)) {
            throw new ValidationException("Start date must be on or before end date.");
        }

        List<Grade> studentGrades = grades.getGrades().stream()
                .filter(grade -> grade.getStudentId().equals(key))
                .filter(grade -> grade.getRecordedOn() == null
                        ? fromInclusive == null && throughInclusive == null
                        : inRange(grade.getRecordedOn(), fromInclusive, throughInclusive))
                .toList();
        Map<String, List<Double>> scoresBySubject = new LinkedHashMap<>();
        BigDecimal scoreSum = BigDecimal.ZERO;
        List<TimelineEvent> timeline = new ArrayList<>();
        for (Grade grade : studentGrades) {
            scoresBySubject.computeIfAbsent(grade.getSubject(), ignored -> new ArrayList<>()).add(grade.getScore());
            scoreSum = scoreSum.add(BigDecimal.valueOf(grade.getScore()));
            timeline.add(new TimelineEvent(grade.getRecordedOn(), key, EventKind.GRADE, grade.getSubject(), grade.getScore(),
                    grade.passed(), grade.passed() ? "Passed" : "Below 10 / 20"));
        }

        List<Attendance> studentAttendance = attendance.getEntries().stream()
                .filter(entry -> entry.getStudentId().equals(key))
                .filter(entry -> inRange(entry.getDate(), fromInclusive, throughInclusive))
                .toList();
        int present = 0;
        int late = 0;
        int absent = 0;
        int excused = 0;
        for (Attendance entry : studentAttendance) {
            switch (entry.getStatus()) {
                case PRESENT -> present++;
                case LATE -> late++;
                case ABSENT -> absent++;
                case EXCUSED -> excused++;
            }
            timeline.add(new TimelineEvent(entry.getDate(), key, EventKind.ATTENDANCE,
                    entry.getStatus().getLabel(), null, false, entry.getNote()));
        }

        Map<String, Double> subjectAverages = new LinkedHashMap<>();
        scoresBySubject.forEach((subject, scores) -> subjectAverages.put(subject, average(scores)));
        timeline.sort(Comparator.comparing(TimelineEvent::date, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(TimelineEvent::kind));
        int attendanceCount = studentAttendance.size();
        double averageScore = studentGrades.isEmpty() ? Double.NaN
                : scoreSum.divide(BigDecimal.valueOf(studentGrades.size()), 2, RoundingMode.HALF_UP).doubleValue();
        double attendanceRate = attendanceCount == 0 ? Double.NaN
                : BigDecimal.valueOf(present + late).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(attendanceCount), 0, RoundingMode.HALF_UP).doubleValue();

        return new StudentReport(student, studentGrades.size(), averageScore, subjectAverages,
                attendanceCount, present, late, absent, excused, attendanceRate, timeline);
    }

    private static boolean inRange(LocalDate date, LocalDate from, LocalDate through) {
        return (from == null || !date.isBefore(from)) && (through == null || !date.isAfter(through));
    }

    private static double average(List<Double> scores) {
        BigDecimal total = scores.stream().map(BigDecimal::valueOf).reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP).doubleValue();
    }

    public enum EventKind {
        ATTENDANCE,
        GRADE
    }

    public record TimelineEvent(LocalDate date, String studentId, EventKind kind, String title,
                                Double score, boolean passed, String detail) {
    }

    public record StudentReport(Student student, int gradeCount, double averageScore,
                                Map<String, Double> subjectAverages, int attendanceCount,
                                int presentCount, int lateCount, int absentCount, int excusedCount,
                                double attendanceRatePercent, List<TimelineEvent> timeline) {
        public StudentReport {
            subjectAverages = Collections.unmodifiableMap(new LinkedHashMap<>(subjectAverages));
            timeline = List.copyOf(timeline);
        }

        public boolean isPassing() {
            return !Double.isNaN(averageScore) && averageScore >= Grade.PASS_MARK;
        }
    }
}
