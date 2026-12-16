package fr.ensta.tp5.school.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelTest {

    @Test
    void studentExposesPropertiesAndFullName() {
        Student student = new Student("S01", "Ada", "Lovelace",
                LocalDate.of(2000, 12, 10), "ada@ensta.fr", "AI 1");

        assertEquals("S01", student.getId());
        assertEquals("Ada", student.getFirstName());
        assertEquals("Lovelace", student.getLastName());
        assertEquals(LocalDate.of(2000, 12, 10), student.getDateOfBirth());
        assertEquals("ada@ensta.fr", student.getEmail());
        assertEquals("AI 1", student.getClassLevel());
        assertEquals("Ada Lovelace", student.getFullName());

        assertEquals("S01", student.idProperty().get());
        assertEquals("Ada", student.firstNameProperty().get());
        assertEquals("Lovelace", student.lastNameProperty().get());
        assertEquals(LocalDate.of(2000, 12, 10), student.dateOfBirthProperty().get());
        assertEquals("ada@ensta.fr", student.emailProperty().get());
        assertEquals("AI 1", student.classLevelProperty().get());
    }

    @Test
    void studentSettersUpdateTheProperties() {
        Student student = new Student("S01", "Ada", "Lovelace",
                LocalDate.of(2000, 12, 10), "ada@ensta.fr", "AI 1");

        student.setFirstName("Augusta");
        student.setLastName("King");
        student.setDateOfBirth(LocalDate.of(1999, 1, 2));
        student.setEmail("augusta@ensta.fr");
        student.setClassLevel("AI 2");
        student.setId("S02");

        assertEquals("Augusta", student.firstNameProperty().get());
        assertEquals("King", student.lastNameProperty().get());
        assertEquals(LocalDate.of(1999, 1, 2), student.dateOfBirthProperty().get());
        assertEquals("augusta@ensta.fr", student.emailProperty().get());
        assertEquals("AI 2", student.classLevelProperty().get());
        assertEquals("S02", student.idProperty().get());
        assertEquals("Augusta King", student.getFullName());
    }

    @Test
    void teacherExposesProperties() {
        Teacher teacher = new Teacher("T01", "Alan Turing", "Computer Science",
                "alan@ensta.fr", "+33 6 12 34 56 78");

        assertEquals("T01", teacher.getId());
        assertEquals("Alan Turing", teacher.getName());
        assertEquals("Computer Science", teacher.getSubject());
        assertEquals("alan@ensta.fr", teacher.getEmail());
        assertEquals("+33 6 12 34 56 78", teacher.getPhone());

        assertEquals("T01", teacher.idProperty().get());
        assertEquals("Alan Turing", teacher.nameProperty().get());
        assertEquals("Computer Science", teacher.subjectProperty().get());
        assertEquals("alan@ensta.fr", teacher.emailProperty().get());
        assertEquals("+33 6 12 34 56 78", teacher.phoneProperty().get());

        teacher.setName("Grace Hopper");
        teacher.setSubject("Compilers");
        teacher.setEmail("grace@ensta.fr");
        teacher.setPhone("0123456789");
        assertEquals("Grace Hopper", teacher.nameProperty().get());
        assertEquals("Compilers", teacher.subjectProperty().get());
        assertEquals("grace@ensta.fr", teacher.emailProperty().get());
        assertEquals("0123456789", teacher.phoneProperty().get());
    }

    @Test
    void gradePassesAtTenAndAbove() {
        assertTrue(new Grade("G001", "S01", "Maths", 20).passed());
        assertTrue(new Grade("G001", "S01", "Maths", 10).passed());
        assertTrue(new Grade("G001", "S01", "Maths", 10.01).passed());
    }

    @Test
    void gradeFailsBelowTen() {
        assertFalse(new Grade("G001", "S01", "Maths", 9.99).passed());
        assertFalse(new Grade("G001", "S01", "Maths", 0).passed());
    }

    @Test
    void gradeKeepsIdReadOnlyWhileOtherPropertiesCanChange() {
        Grade grade = new Grade("G001", "S01", "Maths", 8);

        assertEquals("G001", grade.getId());
        assertEquals("S01", grade.studentIdProperty().get());
        assertEquals("Maths", grade.subjectProperty().get());
        assertEquals(8.0, grade.scoreProperty().get());

        grade.setStudentId("S02");
        grade.setSubject("Physics");
        grade.setScore(15);

        assertEquals("G001", grade.getId());
        assertEquals("S02", grade.studentIdProperty().get());
        assertEquals("Physics", grade.subjectProperty().get());
        assertEquals(15.0, grade.scoreProperty().get());
        assertTrue(grade.passed());

        assertThrows(NoSuchMethodException.class, () -> Grade.class.getMethod("setId", String.class));
    }

    @Test
    void userRecordCarriesSessionFields() {
        User user = new User("admin", "School Administrator", "Administrator");

        assertEquals("admin", user.username());
        assertEquals("School Administrator", user.displayName());
        assertEquals("Administrator", user.role());
    }
}
