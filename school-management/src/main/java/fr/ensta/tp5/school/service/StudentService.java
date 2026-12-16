package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.dao.StudentDao;
import fr.ensta.tp5.school.model.Student;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Single source of truth for student rules. Every mutation is validated first,
 * then applied to the observable list and written through the DAO.
 */
public class StudentService {

    public static final List<String> LEVELS = List.of("CP1", "CP2", "AI 1", "AI 2", "AI 3", "SS 1", "SS 2", "SS 3");
    private static final LocalDate EARLIEST_BIRTH_DATE = LocalDate.of(1950, 1, 1);

    private final StudentDao dao;
    private final ObservableList<Student> students = FXCollections.observableArrayList();
    private final ObservableList<Student> readOnlyStudents = FXCollections.unmodifiableObservableList(students);

    public StudentService(StudentDao dao) {
        this.dao = Objects.requireNonNull(dao, "dao");
        students.setAll(dao.load());
    }

    /** Live, unmodifiable view; changes only happen through this service. */
    public ObservableList<Student> getStudents() {
        return readOnlyStudents;
    }

    public Optional<Student> findById(String id) {
        String key = ValidationRules.clean(id);
        if (key.isEmpty()) {
            return Optional.empty();
        }
        return students.stream().filter(student -> student.getId().equals(key)).findFirst();
    }

    public boolean exists(String id) {
        return findById(id).isPresent();
    }

    public Student add(String id, String firstName, String lastName, LocalDate dateOfBirth, String email, String classLevel) {
        String cleanId = ValidationRules.clean(id);
        validateIdFormat(cleanId);
        if (exists(cleanId)) {
            throw new ValidationException("Student ID already exists: " + cleanId);
        }
        String cleanFirst = ValidationRules.clean(firstName);
        String cleanLast = ValidationRules.clean(lastName);
        String cleanEmail = ValidationRules.clean(email);
        String cleanLevel = ValidationRules.clean(classLevel);
        validateFields(cleanFirst, cleanLast, dateOfBirth, cleanEmail, cleanLevel);

        Student student = new Student(cleanId, cleanFirst, cleanLast, dateOfBirth, cleanEmail, cleanLevel);
        students.add(student);
        dao.save(new ArrayList<>(students));
        return student;
    }

    public void update(String id, String firstName, String lastName, LocalDate dateOfBirth, String email, String classLevel) {
        String cleanId = ValidationRules.clean(id);
        validateIdFormat(cleanId);
        Student student = findById(cleanId)
                .orElseThrow(() -> new ValidationException("Student not found: " + cleanId));
        String cleanFirst = ValidationRules.clean(firstName);
        String cleanLast = ValidationRules.clean(lastName);
        String cleanEmail = ValidationRules.clean(email);
        String cleanLevel = ValidationRules.clean(classLevel);
        validateFields(cleanFirst, cleanLast, dateOfBirth, cleanEmail, cleanLevel);

        student.setFirstName(cleanFirst);
        student.setLastName(cleanLast);
        student.setDateOfBirth(dateOfBirth);
        student.setEmail(cleanEmail);
        student.setClassLevel(cleanLevel);
        dao.save(new ArrayList<>(students));
    }

    public void delete(String id) {
        String cleanId = ValidationRules.clean(id);
        Student student = findById(cleanId)
                .orElseThrow(() -> new ValidationException("Student not found: " + cleanId));
        students.remove(student);
        dao.save(new ArrayList<>(students));
    }

    private static void validateIdFormat(String id) {
        if (id.isEmpty()) {
            throw new ValidationException("Student ID is required.");
        }
        if (!ValidationRules.ID.matcher(id).matches()) {
            throw new ValidationException("Student ID must be 2–12 characters (letters, digits, '_' or '-').");
        }
    }

    private static void validateFields(String firstName, String lastName, LocalDate dateOfBirth,
                                       String email, String classLevel) {
        if (firstName.isEmpty()) {
            throw new ValidationException("First name is required.");
        }
        if (!ValidationRules.PERSON_NAME.matcher(firstName).matches()) {
            throw new ValidationException("First name must be 2–40 characters (letters, spaces, hyphens or apostrophes).");
        }
        if (lastName.isEmpty()) {
            throw new ValidationException("Last name is required.");
        }
        if (!ValidationRules.PERSON_NAME.matcher(lastName).matches()) {
            throw new ValidationException("Last name must be 2–40 characters (letters, spaces, hyphens or apostrophes).");
        }
        if (dateOfBirth == null) {
            throw new ValidationException("Date of birth is required.");
        }
        if (dateOfBirth.isAfter(LocalDate.now())) {
            throw new ValidationException("Date of birth cannot be in the future.");
        }
        if (dateOfBirth.isBefore(EARLIEST_BIRTH_DATE)) {
            throw new ValidationException("Date of birth must be on or after 1 January 1950.");
        }
        if (email.isEmpty()) {
            throw new ValidationException("Email is required.");
        }
        if (!ValidationRules.isValidEmail(email)) {
            throw new ValidationException(ValidationRules.EMAIL_MESSAGE);
        }
        if (classLevel.isEmpty()) {
            throw new ValidationException("Class level is required.");
        }
        if (!LEVELS.contains(classLevel)) {
            throw new ValidationException("Class level must be one of CP1, CP2, AI 1, AI 2, AI 3, SS 1, SS 2, SS 3.");
        }
    }
}
