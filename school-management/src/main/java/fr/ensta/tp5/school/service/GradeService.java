package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.dao.GradeDao;
import fr.ensta.tp5.school.model.Grade;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.time.LocalDate;

/**
 * Grade rules: generated ids, student existence checks, score bounds,
 * averages rounded to two decimals and cascade deletion by student.
 */
public class GradeService {

    public static final double PASS_MARK = Grade.PASS_MARK;
    public static final String SCORE_MESSAGE = "Score must be a number between 0 and 20.";

    private static final Pattern GENERATED_ID = Pattern.compile("G(\\d+)");
    private static final Pattern SCORE_TEXT = Pattern.compile("\\d+(\\.\\d+)?");
    private static final double MAX_SCORE = 20.0;

    private final GradeDao dao;
    private final StudentService studentService;
    private final ObservableList<Grade> grades = FXCollections.observableArrayList();
    private final ObservableList<Grade> readOnlyGrades = FXCollections.unmodifiableObservableList(grades);

    public GradeService(GradeDao dao, StudentService studentService) {
        this.dao = Objects.requireNonNull(dao, "dao");
        this.studentService = Objects.requireNonNull(studentService, "studentService");
        grades.setAll(dao.load());
    }

    /** Live, unmodifiable view; changes only happen through this service. */
    public ObservableList<Grade> getGrades() {
        return readOnlyGrades;
    }

    public Optional<Grade> findById(String id) {
        String key = ValidationRules.clean(id);
        if (key.isEmpty()) {
            return Optional.empty();
        }
        return grades.stream().filter(grade -> grade.getId().equals(key)).findFirst();
    }

    public Grade add(String studentId, String subject, double score) {
        return add(studentId, subject, score, LocalDate.now());
    }

    public Grade add(String studentId, String subject, double score, LocalDate recordedOn) {
        String cleanStudentId = ValidationRules.clean(studentId);
        String cleanSubject = ValidationRules.clean(subject);
        validateStudent(cleanStudentId);
        validateSubject(cleanSubject);
        validateScore(score);

        if (recordedOn == null) {
            throw new ValidationException("Grade recorded date is required.");
        }
        Grade grade = new Grade(nextId(), cleanStudentId, cleanSubject, score, recordedOn);
        grades.add(grade);
        dao.save(new ArrayList<>(grades));
        return grade;
    }

    public void update(String id, String studentId, String subject, double score) {
        String key = ValidationRules.clean(id);
        Grade grade = findById(key)
                .orElseThrow(() -> new ValidationException("Grade not found: " + key));
        String cleanStudentId = ValidationRules.clean(studentId);
        String cleanSubject = ValidationRules.clean(subject);
        validateStudent(cleanStudentId);
        validateSubject(cleanSubject);
        validateScore(score);

        grade.setStudentId(cleanStudentId);
        grade.setSubject(cleanSubject);
        grade.setScore(score);
        dao.save(new ArrayList<>(grades));
    }

    public void delete(String id) {
        String key = ValidationRules.clean(id);
        Grade grade = findById(key)
                .orElseThrow(() -> new ValidationException("Grade not found: " + key));
        grades.remove(grade);
        dao.save(new ArrayList<>(grades));
    }

    /** Removes every grade of a student and returns how many were removed. */
    public int deleteByStudent(String studentId) {
        String key = ValidationRules.clean(studentId);
        if (key.isEmpty()) {
            return 0;
        }
        List<Grade> matches = grades.stream().filter(grade -> grade.getStudentId().equals(key)).toList();
        if (matches.isEmpty()) {
            return 0;
        }
        grades.removeAll(matches);
        dao.save(new ArrayList<>(grades));
        return matches.size();
    }

    /**
     * Arithmetic mean of the student's grades, rounded half-up to two decimals.
     * Returns {@link Double#NaN} when the student has no grades.
     */
    public double averageFor(String studentId) {
        String key = ValidationRules.clean(studentId);
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;
        for (Grade grade : grades) {
            if (grade.getStudentId().equals(key)) {
                sum = sum.add(BigDecimal.valueOf(grade.getScore()));
                count++;
            }
        }
        if (count == 0) {
            return Double.NaN;
        }
        return sum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP).doubleValue();
    }

    /** True when the student has at least one grade and the rounded average is at least 10. */
    public boolean isPassing(String studentId) {
        double average = averageFor(studentId);
        return !Double.isNaN(average) && average >= PASS_MARK;
    }

    /** Parses a score typed by the user; a decimal comma is accepted ("13,5"). */
    public static double parseScore(String raw) {
        String text = ValidationRules.clean(raw).replace(',', '.');
        if (!SCORE_TEXT.matcher(text).matches()) {
            throw new ValidationException(SCORE_MESSAGE);
        }
        double value;
        try {
            value = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new ValidationException(SCORE_MESSAGE);
        }
        if (!Double.isFinite(value) || value < 0.0 || value > MAX_SCORE) {
            throw new ValidationException(SCORE_MESSAGE);
        }
        return value;
    }

    private String nextId() {
        long highest = 0;
        for (Grade grade : grades) {
            Matcher matcher = GENERATED_ID.matcher(grade.getId());
            if (matcher.matches()) {
                try {
                    highest = Math.max(highest, Long.parseLong(matcher.group(1)));
                } catch (NumberFormatException ignored) {
                    // absurdly long suffix: behave as if the id were not generated
                }
            }
        }
        return String.format(Locale.ROOT, "G%03d", highest + 1);
    }

    private void validateStudent(String studentId) {
        if (studentId.isEmpty()) {
            throw new ValidationException("Student is required.");
        }
        if (!studentService.exists(studentId)) {
            throw new ValidationException("Student not found: " + studentId);
        }
    }

    private static void validateSubject(String subject) {
        if (subject.isEmpty()) {
            throw new ValidationException("Subject is required.");
        }
        if (subject.length() < 2 || subject.length() > 40) {
            throw new ValidationException("Subject must be 2–40 characters.");
        }
    }

    private static void validateScore(double score) {
        if (!Double.isFinite(score) || score < 0.0 || score > MAX_SCORE) {
            throw new ValidationException(SCORE_MESSAGE);
        }
    }
}
