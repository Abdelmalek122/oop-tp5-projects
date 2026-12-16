package fr.ensta.tp5.school.dao;

import fr.ensta.tp5.school.model.Grade;
import fr.ensta.tp5.school.model.Attendance;
import fr.ensta.tp5.school.model.AttendanceStatus;
import fr.ensta.tp5.school.model.Student;
import fr.ensta.tp5.school.model.Teacher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvDaoTest {

    @TempDir
    Path tempDir;

    @Test
    void studentDaoWritesHeaderAndRoundTripsAllFields() throws IOException {
        Path file = tempDir.resolve("students.csv");
        CsvStudentDao dao = new CsvStudentDao(file);
        List<Student> students = List.of(
                new Student("S01", "Ada", "Lovelace", LocalDate.of(2000, 12, 10), "ada@ensta.fr", "AI 1"),
                new Student("S02", "Élodie", "O'Connor, Jr.", LocalDate.of(1999, 1, 2), "elodie@ensta.fr", "AI 2"));

        dao.save(students);

        assertEquals("id,firstName,lastName,dateOfBirth,email,classLevel",
                Files.readAllLines(file).get(0));
        List<Student> loaded = dao.load();
        assertEquals(2, loaded.size());
        assertStudentEquals(students.get(0), loaded.get(0));
        assertStudentEquals(students.get(1), loaded.get(1));
    }

    @Test
    void studentDaoLoadsMissingFileAsEmptyList() {
        assertTrue(new CsvStudentDao(tempDir.resolve("missing.csv")).load().isEmpty());
    }

    @Test
    void studentDaoSkipsCorruptRowsAndKeepsFirstDuplicate() throws IOException {
        Path file = tempDir.resolve("students.csv");
        Files.writeString(file, "id,firstName,lastName,dateOfBirth,email,classLevel\n"
                + "S01,Ada,Lovelace,2000-12-10,ada@ensta.fr,AI 1\n"
                + "bad,row\n"
                + "S02,Grace,Hopper,not-a-date,grace@ensta.fr,AI 2\n"
                + ",No,Id,2001-01-01,x@y.fr,CP1\n"
                + "S01,Duplicate,Entry,2001-01-01,dup@y.fr,CP1\n"
                + "S03,Alan,Turing,2002-06-23,alan@ensta.fr,SS 3\n"
                + "S04,Legacy,Student,2001-01-01,legacy@ensta.fr,OLD_LEVEL\n");

        List<Student> loaded = new CsvStudentDao(file).load();

        assertEquals(List.of("S01", "S03"), loaded.stream().map(Student::getId).toList());
        assertEquals("Ada", loaded.get(0).getFirstName());
        assertEquals(LocalDate.of(2002, 6, 23), loaded.get(1).getDateOfBirth());
    }

    @Test
    void studentDaoToleratesHeaderlessFile() throws IOException {
        Path file = tempDir.resolve("students.csv");
        Files.writeString(file, "S01,Ada,Lovelace,2000-12-10,ada@ensta.fr,AI 1\n");

        List<Student> loaded = new CsvStudentDao(file).load();

        assertEquals(1, loaded.size());
        assertEquals("Ada", loaded.get(0).getFirstName());
    }

    @Test
    void teacherDaoRoundTripsAllFields() {
        Path file = tempDir.resolve("teachers.csv");
        CsvTeacherDao dao = new CsvTeacherDao(file);
        List<Teacher> teachers = List.of(
                new Teacher("T01", "Alan Turing", "Computer Science", "alan@ensta.fr", "+33 6 12 34 56 78"),
                new Teacher("T02", "Grace Hopper", "Compilers, \"advanced\"", "grace@ensta.fr", ""));

        dao.save(teachers);
        List<Teacher> loaded = dao.load();

        assertEquals(2, loaded.size());
        for (int i = 0; i < teachers.size(); i++) {
            Teacher expected = teachers.get(i);
            Teacher actual = loaded.get(i);
            assertEquals(expected.getId(), actual.getId());
            assertEquals(expected.getName(), actual.getName());
            assertEquals(expected.getSubject(), actual.getSubject());
            assertEquals(expected.getEmail(), actual.getEmail());
            assertEquals(expected.getPhone(), actual.getPhone());
        }
    }

    @Test
    void teacherDaoSkipsCorruptRowsAndDuplicates() throws IOException {
        Path file = tempDir.resolve("teachers.csv");
        Files.writeString(file, "id,name,subject,email,phone\n"
                + "T01,Alan Turing,CS,alan@ensta.fr,0123456789\n"
                + "T02,Too,Few\n"
                + ",Blank,Id,x@y.fr,0123456789\n"
                + "T01,Duplicate,Entry,dup@y.fr,0123456789\n"
                + "T03,Grace Hopper,Compilers,grace@ensta.fr,\n");

        List<Teacher> loaded = new CsvTeacherDao(file).load();

        assertEquals(List.of("T01", "T03"), loaded.stream().map(Teacher::getId).toList());
        assertEquals("", loaded.get(1).getPhone());
    }

    @Test
    void teacherDaoLoadsMissingFileAsEmptyList() {
        assertTrue(new CsvTeacherDao(tempDir.resolve("missing.csv")).load().isEmpty());
    }

    @Test
    void gradeDaoRoundTripsAllFields() throws IOException {
        Path file = tempDir.resolve("grades.csv");
        CsvGradeDao dao = new CsvGradeDao(file);
        List<Grade> grades = List.of(
                new Grade("G001", "S01", "Maths", 14.5, LocalDate.of(2026, 9, 1)),
                new Grade("G002", "S01", "Physics, lab", 9.25, LocalDate.of(2026, 9, 2)),
                new Grade("G003", "S02", "O'Connor \"test\"", 0, LocalDate.of(2026, 9, 3)));

        dao.save(grades);

        assertEquals("id,studentId,subject,score,recordedOn", Files.readAllLines(file).get(0));
        List<Grade> loaded = dao.load();
        assertEquals(3, loaded.size());
        for (int i = 0; i < grades.size(); i++) {
            assertEquals(grades.get(i).getId(), loaded.get(i).getId());
            assertEquals(grades.get(i).getStudentId(), loaded.get(i).getStudentId());
            assertEquals(grades.get(i).getSubject(), loaded.get(i).getSubject());
            assertEquals(grades.get(i).getScore(), loaded.get(i).getScore(), 0.0);
            assertEquals(grades.get(i).getRecordedOn(), loaded.get(i).getRecordedOn());
        }
    }

    @Test
    void gradeDaoSkipsCorruptRowsAndDuplicates() throws IOException {
        Path file = tempDir.resolve("grades.csv");
        Files.writeString(file, "id,studentId,subject,score\n"
                + "G001,S01,Maths,12.5\n"
                + "G002,S01,TooFew\n"
                + "G003,S01,BadScore,not-a-number\n"
                + "G004,S01,TooHigh,20.5\n"
                + "G005,S01,NotFinite,NaN\n"
                + ",S01,NoId,10\n"
                + "G006,,NoStudent,10\n"
                + "G001,S01,Duplicate,15\n"
                + "G008,S03,InvalidDate,15,not-a-date\n"
                + "G007,S02,Physics,20\n");

        List<Grade> loaded = new CsvGradeDao(file).load();

        assertEquals(List.of("G001", "G007"), loaded.stream().map(Grade::getId).toList());
        assertEquals(20.0, loaded.get(1).getScore(), 0.0);
        assertTrue(loaded.stream().allMatch(grade -> grade.getRecordedOn() == null));
    }

    @Test
    void gradeDaoReadsLegacyRowsAsUndatedAndReadsNewDates() throws IOException {
        Path file = tempDir.resolve("grades.csv");
        Files.writeString(file, "id,studentId,subject,score\n"
                + "G001,S01,Legacy,14\n"
                + "G002,S01,New,16,2026-09-02\n");

        List<Grade> loaded = new CsvGradeDao(file).load();

        assertEquals(2, loaded.size());
        assertEquals(null, loaded.get(0).getRecordedOn());
        assertEquals(LocalDate.of(2026, 9, 2), loaded.get(1).getRecordedOn());
    }

    @Test
    void gradeDaoLoadsMissingFileAsEmptyList() {
        assertTrue(new CsvGradeDao(tempDir.resolve("missing.csv")).load().isEmpty());
    }

    @Test
    void attendanceDaoRoundTripsAndSkipsCorruptRows() throws IOException {
        Path file = tempDir.resolve("attendance.csv");
        CsvAttendanceDao dao = new CsvAttendanceDao(file);
        List<Attendance> entries = List.of(
                new Attendance("A001", "S01", LocalDate.of(2026, 12, 14), AttendanceStatus.PRESENT, "On time"),
                new Attendance("A002", "S02", LocalDate.of(2026, 12, 14), AttendanceStatus.EXCUSED, "Clinic"));

        dao.save(entries);
        Files.writeString(file, Files.readString(file) + "A003,S03,not-a-date,ABSENT,\n"
                + "A004,S04,2026-12-14,UNKNOWN,\n"
                + "A001,S01,2026-12-15,LATE,Duplicate\n");

        List<Attendance> loaded = dao.load();
        assertEquals("id,studentId,date,status,note", Files.readAllLines(file).get(0));
        assertEquals(List.of("A001", "A002"), loaded.stream().map(Attendance::getId).toList());
        assertEquals("On time", loaded.get(0).getNote());
        assertEquals(AttendanceStatus.EXCUSED, loaded.get(1).getStatus());
    }

    private static void assertStudentEquals(Student expected, Student actual) {
        assertEquals(expected.getId(), actual.getId());
        assertEquals(expected.getFirstName(), actual.getFirstName());
        assertEquals(expected.getLastName(), actual.getLastName());
        assertEquals(expected.getDateOfBirth(), actual.getDateOfBirth());
        assertEquals(expected.getEmail(), actual.getEmail());
        assertEquals(expected.getClassLevel(), actual.getClassLevel());
    }
}
