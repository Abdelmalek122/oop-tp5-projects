package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.dao.CsvGradeDao;
import fr.ensta.tp5.school.dao.CsvStudentDao;
import fr.ensta.tp5.school.model.Grade;
import javafx.collections.ObservableList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradeServiceTest {

    private static final String SCORE_ERROR = "Score must be a number between 0 and 20.";

    @TempDir
    Path tempDir;

    private Path dataDir;
    private Path gradesFile;
    private StudentService students;
    private GradeService service;

    @BeforeEach
    void setUp() {
        dataDir = tempDir.resolve("data");
        students = new StudentService(new CsvStudentDao(dataDir.resolve("students.csv")));
        students.add("S01", "Ada", "Lovelace", LocalDate.of(2000, 1, 1), "ada@ensta.fr", "AI 1");
        students.add("S02", "Grace", "Hopper", LocalDate.of(1995, 5, 5), "grace@ensta.fr", "AI 2");
        gradesFile = dataDir.resolve("grades.csv");
        service = new GradeService(new CsvGradeDao(gradesFile), students);
    }

    @Test
    void addGeneratesSequentialIdsAndAllowsRepeatedStudentSubjectPairs() {
        Grade first = service.add("S01", "Maths", 12);
        Grade second = service.add("S02", "Physics", 8);
        Grade third = service.add("S01", "Maths", 15);

        assertEquals("G001", first.getId());
        assertEquals("G002", second.getId());
        assertEquals("G003", third.getId());
        assertEquals(LocalDate.now(), first.getRecordedOn());
        assertEquals(3, service.getGrades().size());
        assertEquals(List.of("G001", "G002", "G003"),
                service.getGrades().stream().map(Grade::getId).toList());
    }

    @Test
    void addStoresProvidedRecordedDateAndRequiresIt() {
        LocalDate date = LocalDate.of(2026, 9, 1);

        Grade grade = service.add("S01", "Mathematics", 12, date);

        assertEquals(date, grade.getRecordedOn());
        assertThrows(ValidationException.class, () -> service.add("S01", "Physics", 10, null));
    }

    @Test
    void generatedIdsContinueAfterTheHighestExistingNumber() throws IOException {
        Files.createDirectories(dataDir);
        Files.writeString(gradesFile, "id,studentId,subject,score\n"
                + "G007,S01,Maths,12\n"
                + "G003,S02,Physics,8\n"
                + "LEGACY,S01,Old exam,9\n");

        GradeService reloaded = new GradeService(new CsvGradeDao(gradesFile), students);

        assertEquals("G008", reloaded.add("S01", "Chemistry", 11).getId());
        assertEquals("G009", reloaded.add("S02", "Biology", 13).getId());
    }

    @Test
    void trimsStudentIdAndSubject() {
        Grade grade = service.add(" S01 ", "  Algebra  ", 11);

        assertEquals("S01", grade.getStudentId());
        assertEquals("Algebra", grade.getSubject());
    }

    @Test
    void addPersistsAndReloadsIncludingSpecialCharacters() {
        service.add("S01", "Maths, \"advanced\"", 14.5);
        service.add("S02", "Physics\nlab", 9.25);

        GradeService reloaded = new GradeService(new CsvGradeDao(gradesFile), students);

        assertEquals(2, reloaded.getGrades().size());
        assertEquals("Maths, \"advanced\"", reloaded.getGrades().get(0).getSubject());
        assertEquals(14.5, reloaded.getGrades().get(0).getScore(), 0.0);
        assertEquals("Physics\nlab", reloaded.getGrades().get(1).getSubject());
        assertEquals("G002", reloaded.getGrades().get(1).getId());
    }

    @Test
    void rejectsBlankOrUnknownStudent() {
        assertMessage("Student is required.", () -> service.add("  ", "Maths", 10));
        assertMessage("Student is required.", () -> service.add(null, "Maths", 10));
        assertMessage("Student not found: S99", () -> service.add("S99", "Maths", 10));
        assertTrue(service.getGrades().isEmpty());
    }

    @Test
    void rejectsBlankAndMalformedSubject() {
        assertMessage("Subject is required.", () -> service.add("S01", "  ", 10));
        assertMessage("Subject is required.", () -> service.add("S01", null, 10));
        assertMessage("Subject must be 2–40 characters.", () -> service.add("S01", "M", 10));
        assertMessage("Subject must be 2–40 characters.", () -> service.add("S01", "s".repeat(41), 10));
    }

    @Test
    void acceptsBoundarySubjectLengths() {
        assertEquals("Ma", service.add("S01", "Ma", 10).getSubject());
        assertEquals("s".repeat(40), service.add("S01", "s".repeat(40), 10).getSubject());
    }

    @Test
    void rejectsScoresOutsideRangeOrNotFinite() {
        for (double bad : new double[]{-0.01, -1, 20.01, 100, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertMessage(SCORE_ERROR, () -> service.add("S01", "Maths", bad));
        }
        assertTrue(service.getGrades().isEmpty());
    }

    @Test
    void acceptsBoundaryScores() {
        assertEquals(0.0, service.add("S01", "Maths", 0).getScore(), 0.0);
        assertEquals(20.0, service.add("S01", "Maths", 20).getScore(), 0.0);
        assertEquals(12.345, service.add("S01", "Maths", 12.345).getScore(), 0.0);
    }

    @Test
    void failedAddDoesNotConsumeAnId() {
        assertThrows(ValidationException.class, () -> service.add("S99", "Maths", 10));
        assertThrows(ValidationException.class, () -> service.add("S01", "Maths", 25));

        assertEquals("G001", service.add("S01", "Maths", 10).getId());
        assertEquals(1, service.getGrades().size());
    }

    @Test
    void updateChangesGradeAndPersists() {
        Grade grade = service.add("S01", "Maths", 8);

        service.update("G001", "S02", "Physics", 17.5);

        assertEquals(1, service.getGrades().size());
        assertSame(grade, service.getGrades().get(0));
        assertEquals("G001", grade.getId());
        assertEquals("S02", grade.getStudentId());
        assertEquals("Physics", grade.getSubject());
        assertEquals(17.5, grade.getScore(), 0.0);

        GradeService reloaded = new GradeService(new CsvGradeDao(gradesFile), students);
        assertEquals("S02", reloaded.findById("G001").orElseThrow().getStudentId());
        assertEquals(17.5, reloaded.findById("G001").orElseThrow().getScore(), 0.0);
    }

    @Test
    void updateRejectsUnknownGrade() {
        assertMessage("Grade not found: G999", () -> service.update("G999", "S01", "Maths", 10));
    }

    @Test
    void failedUpdateLeavesTheGradeUnchanged() {
        service.add("S01", "Maths", 8);

        assertMessage("Student not found: S99", () -> service.update("G001", "S99", "Maths", 10));
        assertMessage("Subject must be 2–40 characters.", () -> service.update("G001", "S01", "M", 10));
        assertMessage(SCORE_ERROR, () -> service.update("G001", "S01", "Maths", 21));

        Grade stored = service.findById("G001").orElseThrow();
        assertEquals("S01", stored.getStudentId());
        assertEquals("Maths", stored.getSubject());
        assertEquals(8.0, stored.getScore(), 0.0);
    }

    @Test
    void deleteRemovesGradeAndPersists() {
        service.add("S01", "Maths", 8);
        service.add("S01", "Physics", 12);

        service.delete("G001");

        assertEquals(List.of("G002"), service.getGrades().stream().map(Grade::getId).toList());
        assertTrue(service.findById("G001").isEmpty());
        assertEquals(1, new GradeService(new CsvGradeDao(gradesFile), students).getGrades().size());
    }

    @Test
    void deleteRejectsUnknownGrade() {
        assertMessage("Grade not found: G999", () -> service.delete("G999"));
    }

    @Test
    void deletedHighestIdCanBeReusedAsTheNextGeneratedId() {
        service.add("S01", "Maths", 8);
        service.add("S01", "Physics", 12);

        service.delete("G002");

        assertEquals("G002", service.add("S01", "Chemistry", 14).getId());
    }

    @Test
    void deleteByStudentRemovesOnlyThatStudentsGradesAndReturnsTheCount() throws IOException {
        service.add("S01", "Maths", 8);
        service.add("S02", "Physics", 12);
        service.add("S01", "Chemistry", 14);

        int removed = service.deleteByStudent("S01");

        assertEquals(2, removed);
        assertEquals(List.of("G002"), service.getGrades().stream().map(Grade::getId).toList());
        assertEquals(1, new GradeService(new CsvGradeDao(gradesFile), students).getGrades().size());

        byte[] before = Files.readAllBytes(gradesFile);
        assertEquals(0, service.deleteByStudent("S01"));
        assertEquals(0, service.deleteByStudent("S99"));
        assertEquals(0, service.deleteByStudent(null));
        assertEquals(0, service.deleteByStudent("  "));
        assertEquals(new String(before), new String(Files.readAllBytes(gradesFile)));
    }

    @Test
    void averageIsNaNAndNotPassingWhenThereAreNoGrades() {
        assertTrue(Double.isNaN(service.averageFor("S01")));
        assertTrue(Double.isNaN(service.averageFor("S99")));
        assertFalse(service.isPassing("S01"));
        assertFalse(service.isPassing("S99"));
    }

    @Test
    void averageUsesOnlyTheStudentsOwnGrades() {
        service.add("S01", "Maths", 10);
        service.add("S02", "Maths", 20);
        service.add("S01", "Physics", 14);

        assertEquals(12.0, service.averageFor("S01"), 0.0);
        assertEquals(20.0, service.averageFor("S02"), 0.0);
    }

    @Test
    void averageIsRoundedToTwoDecimalsHalfUp() {
        service.add("S01", "Maths", 12.345);
        assertEquals(12.35, service.averageFor("S01"), 0.0);

        service.add("S01", "Physics", 13.7);
        service.add("S01", "Chemistry", 15.1);
        // (12.345 + 13.7 + 15.1) / 3 = 13.715 -> 13.72
        assertEquals(13.72, service.averageFor("S01"), 0.0);

        service.add("S02", "Maths", 10.004);
        assertEquals(10.0, service.averageFor("S02"), 0.0);

        service.add("S02", "Physics", 10.005);
        // (10.004 + 10.005) / 2 = 10.0045 -> 10.0
        assertEquals(10.0, service.averageFor("S02"), 0.0);
    }

    @Test
    void passMarkIsTenOnTheRoundedAverage() {
        service.add("S01", "Maths", 10.0);
        assertTrue(service.isPassing("S01"));
        assertEquals(10.0, service.averageFor("S01"), 0.0);

        service.add("S02", "Maths", 9.99);
        assertFalse(service.isPassing("S02"));

        students.add("S03", "Linus", "Torvalds", LocalDate.of(1990, 1, 1), "linus@ensta.fr", "CP1");
        service.add("S03", "Maths", 9.98);
        service.add("S03", "Physics", 10.0);
        assertEquals(9.99, service.averageFor("S03"), 0.0);
        assertFalse(service.isPassing("S03"));

        students.add("S04", "Margaret", "Hamilton", LocalDate.of(1991, 1, 1), "margaret@ensta.fr", "CP1");
        service.add("S04", "Maths", 9.99);
        service.add("S04", "Physics", 10.0);
        assertEquals(10.0, service.averageFor("S04"), 0.0);
        assertTrue(service.isPassing("S04"));
    }

    @Test
    void averagesUpdateLiveWhenGradesChange() {
        service.add("S01", "Maths", 8);
        assertEquals(8.0, service.averageFor("S01"), 0.0);

        service.add("S01", "Physics", 14);
        assertEquals(11.0, service.averageFor("S01"), 0.0);
        assertTrue(service.isPassing("S01"));

        service.update("G002", "S01", "Physics", 8);
        assertEquals(8.0, service.averageFor("S01"), 0.0);
        assertFalse(service.isPassing("S01"));

        service.delete("G002");
        assertEquals(8.0, service.averageFor("S01"), 0.0);

        service.delete("G001");
        assertTrue(Double.isNaN(service.averageFor("S01")));
    }

    @Test
    void observableViewIsLiveAndUnmodifiable() {
        ObservableList<Grade> view = service.getGrades();
        assertTrue(view.isEmpty());

        Grade grade = service.add("S01", "Maths", 8);
        assertEquals(1, view.size());
        assertSame(grade, view.get(0));
        assertThrows(UnsupportedOperationException.class, view::clear);

        service.delete("G001");
        assertTrue(view.isEmpty());
    }

    @Test
    void parseScoreAcceptsPlainAndCommaDecimals() {
        assertEquals(13.5, GradeService.parseScore("13.5"), 0.0);
        assertEquals(13.5, GradeService.parseScore("13,5"), 0.0);
        assertEquals(20.0, GradeService.parseScore(" 20 "), 0.0);
        assertEquals(0.0, GradeService.parseScore("0"), 0.0);
        assertEquals(9.75, GradeService.parseScore("09,75"), 0.0);
    }

    @Test
    void parseScoreRejectsBlankJunkAndOutOfRangeValues() {
        for (String bad : new String[]{"", "   ", null, "abc", "21", "-1", "NaN", "Infinity", "12,3,4", "13.5.2"}) {
            ValidationException error = assertThrows(ValidationException.class, () -> GradeService.parseScore(bad));
            assertEquals(SCORE_ERROR, error.getMessage());
        }
    }

    private static void assertMessage(String expected, Executable action) {
        ValidationException error = assertThrows(ValidationException.class, action);
        assertEquals(expected, error.getMessage());
    }
}
