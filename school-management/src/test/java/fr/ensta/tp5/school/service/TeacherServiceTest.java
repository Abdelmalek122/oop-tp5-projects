package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.dao.CsvTeacherDao;
import fr.ensta.tp5.school.model.Teacher;
import javafx.collections.ObservableList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeacherServiceTest {

    @TempDir
    Path tempDir;

    private Path file;
    private TeacherService service;

    @BeforeEach
    void setUp() {
        file = tempDir.resolve("teachers.csv");
        service = new TeacherService(new CsvTeacherDao(file));
    }

    @Test
    void addsValidTeacherAndPersists() {
        Teacher teacher = service.add("T01", "Alan Turing", "Computer Science", "alan@ensta.fr", "+33 6 12 34 56 78");

        assertEquals("T01", teacher.getId());
        assertEquals("Alan Turing", teacher.getName());
        assertEquals("Computer Science", teacher.getSubject());
        assertEquals("alan@ensta.fr", teacher.getEmail());
        assertEquals("+33 6 12 34 56 78", teacher.getPhone());
        assertEquals(1, service.getTeachers().size());
        assertTrue(Files.exists(file));
        assertSame(teacher, service.findById("T01").orElseThrow());
        assertTrue(service.exists("T01"));
        assertFalse(service.exists("T02"));
    }

    @Test
    void trimsTextFieldsBeforeSaving() {
        Teacher teacher = service.add(" T01 ", "  Alan Turing ", " Computer Science ", " alan@ensta.fr ", " 0123456789 ");

        assertEquals("T01", teacher.getId());
        assertEquals("Alan Turing", teacher.getName());
        assertEquals("Computer Science", teacher.getSubject());
        assertEquals("alan@ensta.fr", teacher.getEmail());
        assertEquals("0123456789", teacher.getPhone());
    }

    @Test
    void treatsBlankOrNullPhoneAsEmpty() {
        assertEquals("", service.add("T01", "Alan Turing", "CS", "alan@ensta.fr", "   ").getPhone());
        assertEquals("", service.add("T02", "Grace Hopper", "Compilers", "grace@ensta.fr", null).getPhone());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejectsBlankId(String id) {
        assertMessage("Teacher ID is required.", () -> service.add(id, "Alan Turing", "CS", "alan@ensta.fr", "0123456789"));
    }

    @Test
    void rejectsNullId() {
        assertMessage("Teacher ID is required.", () -> service.add(null, "Alan Turing", "CS", "alan@ensta.fr", "0123456789"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"T", "1234567890123", "T 01", "T@01", "T.01", "É01"})
    void rejectsMalformedIds(String id) {
        assertMessage("Teacher ID must be 2–12 characters (letters, digits, '_' or '-').",
                () -> service.add(id, "Alan Turing", "CS", "alan@ensta.fr", "0123456789"));
    }

    @Test
    void rejectsDuplicateId() {
        service.add("T01", "Alan Turing", "CS", "alan@ensta.fr", "0123456789");

        assertMessage("Teacher ID already exists: T01",
                () -> service.add("T01", "Grace Hopper", "Compilers", "grace@ensta.fr", "0123456789"));
        assertEquals(1, service.getTeachers().size());
    }

    @Test
    void rejectsMissingAndOutOfRangeNameOrSubject() {
        assertMessage("Name is required.", () -> service.add("T01", "  ", "CS", "alan@ensta.fr", "0123456789"));
        assertMessage("Name is required.", () -> service.add("T01", null, "CS", "alan@ensta.fr", "0123456789"));
        assertMessage("Name must be 2–60 characters.", () -> service.add("T01", "A", "CS", "alan@ensta.fr", "0123456789"));
        assertMessage("Name must be 2–60 characters.", () -> service.add("T01", "n".repeat(61), "CS", "alan@ensta.fr", "0123456789"));

        assertMessage("Subject is required.", () -> service.add("T01", "Alan Turing", "  ", "alan@ensta.fr", "0123456789"));
        assertMessage("Subject is required.", () -> service.add("T01", "Alan Turing", null, "alan@ensta.fr", "0123456789"));
        assertMessage("Subject must be 2–60 characters.", () -> service.add("T01", "Alan Turing", "C", "alan@ensta.fr", "0123456789"));
        assertMessage("Subject must be 2–60 characters.", () -> service.add("T01", "Alan Turing", "s".repeat(61), "alan@ensta.fr", "0123456789"));
    }

    @Test
    void acceptsBoundaryLengthsForNameAndSubject() {
        Teacher min = service.add("T01", "Al", "CS", "alan@ensta.fr", null);
        assertEquals("Al", min.getName());
        assertEquals("CS", min.getSubject());

        Teacher max = service.add("T02", "n".repeat(60), "s".repeat(60), "max@ensta.fr", null);
        assertEquals(60, max.getName().length());
        assertEquals(60, max.getSubject().length());

        Teacher decorated = service.add("T03", "Dr. Ada Lovelace", "Algorithms & Data Structures", "ada@ensta.fr", null);
        assertEquals("Dr. Ada Lovelace", decorated.getName());
    }

    @Test
    void rejectsMissingAndMalformedEmails() {
        assertMessage("Email is required.", () -> service.add("T01", "Alan Turing", "CS", " ", "0123456789"));
        String emailError = "Enter a valid email address, for example name@example.com.";
        for (String bad : List.of("alan", "alan@", "alan@ensta", "alan@ensta.f", "alan @ensta.fr", "alan@ensta..fr")) {
            assertMessage(emailError, () -> service.add("T01", "Alan Turing", "CS", bad, "0123456789"));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"0123456789", "+33 6 12 34 56 78", "555-123.4567", "+1 555 010 9999", "1234567", "12.34.56.78", "123456789012345"})
    void acceptsValidPhoneFormats(String phone) {
        assertEquals(phone, service.add("T01", "Alan Turing", "CS", "alan@ensta.fr", phone).getPhone());
    }

    @ParameterizedTest
    @ValueSource(strings = {"123456", "1234567890123456", "phone-number", "+", "++1234567", "+ 1234567", "0123456789x", "1234567-", "(555) 123-4567"})
    void rejectsMalformedPhones(String phone) {
        assertMessage("Phone must contain 7–15 digits, with an optional leading '+' (spaces, dots or hyphens allowed).",
                () -> service.add("T01", "Alan Turing", "CS", "alan@ensta.fr", phone));
    }

    @Test
    void failedValidationLeavesNoTrace() {
        assertThrows(ValidationException.class, () -> service.add("T01", "A", "CS", "alan@ensta.fr", "0123456789"));

        assertTrue(service.getTeachers().isEmpty());
        assertFalse(Files.exists(file));
    }

    @Test
    void updateChangesExistingTeacherAndPersists() {
        Teacher teacher = service.add("T01", "Alan Turing", "CS", "alan@ensta.fr", "0123456789");

        service.update("T01", "Grace Hopper", "Compilers", "grace@ensta.fr", "+1 555 010 9999");

        assertEquals(1, service.getTeachers().size());
        assertSame(teacher, service.getTeachers().get(0));
        assertEquals("Grace Hopper", teacher.getName());
        assertEquals("Compilers", teacher.getSubject());
        assertEquals("grace@ensta.fr", teacher.getEmail());
        assertEquals("+1 555 010 9999", teacher.getPhone());

        TeacherService reloaded = new TeacherService(new CsvTeacherDao(file));
        assertEquals("Grace Hopper", reloaded.findById("T01").orElseThrow().getName());
    }

    @Test
    void updateRejectsUnknownIdAndInvalidFields() {
        assertMessage("Teacher not found: T99",
                () -> service.update("T99", "Alan Turing", "CS", "alan@ensta.fr", "0123456789"));

        service.add("T01", "Alan Turing", "CS", "alan@ensta.fr", "0123456789");
        assertMessage("Subject must be 2–60 characters.",
                () -> service.update("T01", "Alan Turing", "C", "alan@ensta.fr", "0123456789"));
        assertEquals("CS", service.findById("T01").orElseThrow().getSubject());
    }

    @Test
    void deleteRemovesTeacherAndPersists() {
        service.add("T01", "Alan Turing", "CS", "alan@ensta.fr", "0123456789");
        service.add("T02", "Grace Hopper", "Compilers", "grace@ensta.fr", "0123456789");

        service.delete("T01");

        assertEquals(List.of("T02"), service.getTeachers().stream().map(Teacher::getId).toList());
        assertTrue(service.findById("T01").isEmpty());
        assertEquals(1, new TeacherService(new CsvTeacherDao(file)).getTeachers().size());
    }

    @Test
    void deleteRejectsUnknownId() {
        assertMessage("Teacher not found: T99", () -> service.delete("T99"));
    }

    @Test
    void reloadsPersistedTeachersInInsertionOrder() {
        service.add("T02", "Grace Hopper", "Compilers", "grace@ensta.fr", "0123456789");
        service.add("T01", "Alan Turing", "CS", "alan@ensta.fr", "0123456789");

        TeacherService reloaded = new TeacherService(new CsvTeacherDao(file));

        assertEquals(List.of("T02", "T01"), reloaded.getTeachers().stream().map(Teacher::getId).toList());
        assertEquals("Compilers", reloaded.findById("T02").orElseThrow().getSubject());
    }

    @Test
    void observableViewIsLiveAndUnmodifiable() {
        ObservableList<Teacher> view = service.getTeachers();
        assertTrue(view.isEmpty());

        Teacher teacher = service.add("T01", "Alan Turing", "CS", "alan@ensta.fr", "0123456789");
        assertEquals(1, view.size());
        assertSame(teacher, view.get(0));
        assertThrows(UnsupportedOperationException.class, view::clear);

        service.delete("T01");
        assertTrue(view.isEmpty());
    }

    private static void assertMessage(String expected, Executable action) {
        ValidationException error = assertThrows(ValidationException.class, action);
        assertEquals(expected, error.getMessage());
    }
}
