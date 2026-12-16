package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.dao.CsvStudentDao;
import fr.ensta.tp5.school.model.Student;
import javafx.collections.ObservableList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentServiceTest {

    private static final LocalDate DOB = LocalDate.of(2000, 5, 17);

    @TempDir
    Path tempDir;

    private Path file;
    private StudentService service;

    @BeforeEach
    void setUp() {
        file = tempDir.resolve("students.csv");
        service = new StudentService(new CsvStudentDao(file));
    }

    @Test
    void addsValidStudentAndPersistsIt() {
        Student student = service.add("S01", "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1");

        assertEquals("S01", student.getId());
        assertEquals("Ada Lovelace", student.getFullName());
        assertEquals(1, service.getStudents().size());
        assertTrue(Files.exists(file));
        assertSame(student, service.findById("S01").orElseThrow());
        assertTrue(service.exists("S01"));
        assertFalse(service.exists("S02"));
    }

    @Test
    void trimsTextFieldsBeforeSaving() {
        Student student = service.add("  S01 ", "  Ada  ", " Lovelace ", DOB, " ada@ensta.fr ", " AI 1 ");

        assertEquals("S01", student.getId());
        assertEquals("Ada", student.getFirstName());
        assertEquals("Lovelace", student.getLastName());
        assertEquals("ada@ensta.fr", student.getEmail());
        assertEquals("AI 1", student.getClassLevel());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejectsBlankId(String id) {
        assertMessage("Student ID is required.", () -> service.add(id, "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1"));
    }

    @Test
    void rejectsNullId() {
        assertMessage("Student ID is required.", () -> service.add(null, "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"A", "1234567890123", "S 01", "S@01", "S.01", "S/01", "É01"})
    void rejectsMalformedIds(String id) {
        assertMessage("Student ID must be 2–12 characters (letters, digits, '_' or '-').",
                () -> service.add(id, "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"S1", "s_01-A", "AB", "123456789012", "a-b_c9"})
    void acceptsWellFormedIds(String id) {
        Student student = service.add(id, "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1");
        assertEquals(id, student.getId());
    }

    @Test
    void rejectsDuplicateIdWithoutChangingExistingStudent() {
        service.add("S01", "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1");

        assertMessage("Student ID already exists: S01", () -> service.add("S01", "Grace", "Hopper", DOB, "grace@ensta.fr", "AI 2"));

        assertEquals(1, service.getStudents().size());
        assertEquals("Ada", service.getStudents().get(0).getFirstName());
    }

    @Test
    void rejectsMissingAndMalformedNames() {
        assertMessage("First name is required.", () -> service.add("S01", "  ", "Lovelace", DOB, "ada@ensta.fr", "AI 1"));
        assertMessage("First name is required.", () -> service.add("S01", null, "Lovelace", DOB, "ada@ensta.fr", "AI 1"));
        assertMessage("Last name is required.", () -> service.add("S01", "Ada", " ", DOB, "ada@ensta.fr", "AI 1"));
        assertMessage("Last name is required.", () -> service.add("S01", "Ada", null, DOB, "ada@ensta.fr", "AI 1"));

        String nameError = "First name must be 2–40 characters (letters, spaces, hyphens or apostrophes).";
        String lastError = "Last name must be 2–40 characters (letters, spaces, hyphens or apostrophes).";
        assertMessage(nameError, () -> service.add("S01", "A", "Lovelace", DOB, "ada@ensta.fr", "AI 1"));
        assertMessage(nameError, () -> service.add("S01", "Ada2", "Lovelace", DOB, "ada@ensta.fr", "AI 1"));
        assertMessage(nameError, () -> service.add("S01", "Ada!", "Lovelace", DOB, "ada@ensta.fr", "AI 1"));
        assertMessage(nameError, () -> service.add("S01", "x".repeat(41), "Lovelace", DOB, "ada@ensta.fr", "AI 1"));
        assertMessage(nameError, () -> service.add("S01", "--", "Lovelace", DOB, "ada@ensta.fr", "AI 1"));
        assertMessage(lastError, () -> service.add("S01", "Ada", "L", DOB, "ada@ensta.fr", "AI 1"));
        assertMessage(lastError, () -> service.add("S01", "Ada", "Love-lace_1", DOB, "ada@ensta.fr", "AI 1"));
        assertMessage(lastError, () -> service.add("S01", "Ada", "y".repeat(41), DOB, "ada@ensta.fr", "AI 1"));
    }

    @Test
    void acceptsNamesWithAccentsHyphensApostrophesAndSpaces() {
        Student student = service.add("S01", "Élodie", "O'Connor - de la Cruz", DOB, "elodie@ensta.fr", "CP1");

        assertEquals("Élodie", student.getFirstName());
        assertEquals("O'Connor - de la Cruz", student.getLastName());
    }

    @Test
    void rejectsMissingDateOfBirth() {
        assertMessage("Date of birth is required.", () -> service.add("S01", "Ada", "Lovelace", null, "ada@ensta.fr", "AI 1"));
    }

    @Test
    void rejectsFutureDateOfBirth() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        assertMessage("Date of birth cannot be in the future.", () -> service.add("S01", "Ada", "Lovelace", tomorrow, "ada@ensta.fr", "AI 1"));
    }

    @Test
    void acceptsTodayAsDateOfBirth() {
        Student student = service.add("S01", "Ada", "Lovelace", LocalDate.now(), "ada@ensta.fr", "AI 1");
        assertEquals(LocalDate.now(), student.getDateOfBirth());
    }

    @Test
    void enforcesThe1950LowerBoundInclusively() {
        assertMessage("Date of birth must be on or after 1 January 1950.",
                () -> service.add("S01", "Ada", "Lovelace", LocalDate.of(1949, 12, 31), "ada@ensta.fr", "AI 1"));

        Student oldest = service.add("S01", "Ada", "Lovelace", LocalDate.of(1950, 1, 1), "ada@ensta.fr", "AI 1");
        assertEquals(LocalDate.of(1950, 1, 1), oldest.getDateOfBirth());
    }

    @Test
    void rejectsMissingAndMalformedEmails() {
        assertMessage("Email is required.", () -> service.add("S01", "Ada", "Lovelace", DOB, "  ", "AI 1"));
        assertMessage("Email is required.", () -> service.add("S01", "Ada", "Lovelace", DOB, null, "AI 1"));

        String emailError = "Enter a valid email address, for example name@example.com.";
        for (String bad : List.of("ada", "ada@", "@ensta.fr", "ada@ensta", "ada@ensta.f", "ada @ensta.fr",
                "ada@ensta..fr", "ada@@ensta.fr", "ada@-ensta.fr", "ada@ensta-.fr", "ada..x@ensta.fr", "ada@ensta.fr.")) {
            assertMessage(emailError, () -> service.add("S01", "Ada", "Lovelace", DOB, bad, "AI 1"));
        }
    }

    @Test
    void acceptsStandardEmails() {
        int index = 0;
        for (String good : List.of("ada@ensta.fr", "ada.lovelace+notes@sub.ensta.fr", "a_b-c%d@school-1.edu", "ADA@ENSTA.FR")) {
            // Distinct index keeps file names unique even on case-insensitive file systems.
            StudentService fresh = new StudentService(new CsvStudentDao(tempDir.resolve("email" + (index++) + ".csv")));
            assertEquals(good, fresh.add("S01", "Ada", "Lovelace", DOB, good, "AI 1").getEmail());
        }
    }

    @Test
    void rejectsBlankOrUnknownClassLevel() {
        assertMessage("Class level is required.", () -> service.add("S01", "Ada", "Lovelace", DOB, "ada@ensta.fr", " "));
        assertMessage("Class level is required.", () -> service.add("S01", "Ada", "Lovelace", DOB, "ada@ensta.fr", null));
        assertMessage("Class level must be one of CP1, CP2, AI 1, AI 2, AI 3, SS 1, SS 2, SS 3.",
                () -> service.add("S01", "Ada", "Lovelace", DOB, "ada@ensta.fr", "L4"));
    }

    @Test
    void exposesTheEightAlgerianClassLevels() {
        assertEquals(List.of("CP1", "CP2", "AI 1", "AI 2", "AI 3", "SS 1", "SS 2", "SS 3"), StudentService.LEVELS);
        for (String level : StudentService.LEVELS) {
            StudentService fresh = new StudentService(new CsvStudentDao(tempDir.resolve(level + ".csv")));
            assertEquals(level, fresh.add("S01", "Ada", "Lovelace", DOB, "ada@ensta.fr", level).getClassLevel());
        }
    }

    @Test
    void failedValidationLeavesNoTrace() {
        assertThrows(ValidationException.class, () -> service.add("S01", "A", "Lovelace", DOB, "ada@ensta.fr", "AI 1"));

        assertTrue(service.getStudents().isEmpty());
        assertFalse(Files.exists(file));
    }

    @Test
    void updateChangesExistingStudentAndPersists() {
        Student student = service.add("S01", "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1");

        service.update("S01", "Augusta", "King", LocalDate.of(1999, 1, 2), "augusta@ensta.fr", "AI 2");

        assertEquals(1, service.getStudents().size());
        assertSame(student, service.getStudents().get(0));
        assertEquals("Augusta", student.getFirstName());
        assertEquals("King", student.getLastName());
        assertEquals(LocalDate.of(1999, 1, 2), student.getDateOfBirth());
        assertEquals("augusta@ensta.fr", student.getEmail());
        assertEquals("AI 2", student.getClassLevel());

        StudentService reloaded = new StudentService(new CsvStudentDao(file));
        assertEquals("Augusta", reloaded.findById("S01").orElseThrow().getFirstName());
        assertEquals("AI 2", reloaded.findById("S01").orElseThrow().getClassLevel());
    }

    @Test
    void updateRejectsUnknownId() {
        assertMessage("Student not found: S99",
                () -> service.update("S99", "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1"));
        assertTrue(service.getStudents().isEmpty());
    }

    @Test
    void updateStillValidatesFields() {
        service.add("S01", "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1");

        assertMessage("Enter a valid email address, for example name@example.com.",
                () -> service.update("S01", "Ada", "Lovelace", DOB, "not-an-email", "AI 1"));
        assertMessage("Student ID must be 2–12 characters (letters, digits, '_' or '-').",
                () -> service.update("S!", "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1"));

        Student stored = service.findById("S01").orElseThrow();
        assertEquals("ada@ensta.fr", stored.getEmail());
        assertEquals("AI 1", stored.getClassLevel());
    }

    @Test
    void deleteRemovesStudentAndPersists() {
        service.add("S01", "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1");
        service.add("S02", "Grace", "Hopper", DOB, "grace@ensta.fr", "AI 2");

        service.delete("S01");

        assertEquals(List.of("S02"), service.getStudents().stream().map(Student::getId).toList());
        assertTrue(service.findById("S01").isEmpty());
        assertEquals(1, new StudentService(new CsvStudentDao(file)).getStudents().size());
    }

    @Test
    void deleteRejectsUnknownId() {
        assertMessage("Student not found: S99", () -> service.delete("S99"));
    }

    @Test
    void reloadsPersistedStudentsInInsertionOrder() {
        service.add("S02", "Grace", "Hopper", DOB, "grace@ensta.fr", "AI 2");
        service.add("S01", "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1");
        service.update("S02", "Grace", "Hopper", DOB, "grace@ensta.fr", "AI 3");

        StudentService reloaded = new StudentService(new CsvStudentDao(file));

        assertEquals(List.of("S02", "S01"), reloaded.getStudents().stream().map(Student::getId).toList());
        assertEquals("AI 3", reloaded.findById("S02").orElseThrow().getClassLevel());
        assertTrue(reloaded.exists("S01"));
    }

    @Test
    void observableViewIsLiveAndUnmodifiable() {
        ObservableList<Student> view = service.getStudents();
        assertTrue(view.isEmpty());

        Student student = service.add("S01", "Ada", "Lovelace", DOB, "ada@ensta.fr", "AI 1");
        assertEquals(1, view.size());
        assertSame(student, view.get(0));

        assertThrows(UnsupportedOperationException.class, view::clear);
        assertThrows(UnsupportedOperationException.class, () -> view.remove(0));

        service.delete("S01");
        assertTrue(view.isEmpty());
    }

    private static void assertMessage(String expected, Executable action) {
        ValidationException error = assertThrows(ValidationException.class, action);
        assertEquals(expected, error.getMessage());
    }
}
