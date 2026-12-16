package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.dao.TeacherDao;
import fr.ensta.tp5.school.model.Teacher;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Single source of truth for teacher rules, backed by a DAO for persistence. */
public class TeacherService {

    private static final String PHONE_MESSAGE =
            "Phone must contain 7–15 digits, with an optional leading '+' (spaces, dots or hyphens allowed).";

    private final TeacherDao dao;
    private final ObservableList<Teacher> teachers = FXCollections.observableArrayList();
    private final ObservableList<Teacher> readOnlyTeachers = FXCollections.unmodifiableObservableList(teachers);

    public TeacherService(TeacherDao dao) {
        this.dao = Objects.requireNonNull(dao, "dao");
        teachers.setAll(dao.load());
    }

    /** Live, unmodifiable view; changes only happen through this service. */
    public ObservableList<Teacher> getTeachers() {
        return readOnlyTeachers;
    }

    public Optional<Teacher> findById(String id) {
        String key = ValidationRules.clean(id);
        if (key.isEmpty()) {
            return Optional.empty();
        }
        return teachers.stream().filter(teacher -> teacher.getId().equals(key)).findFirst();
    }

    public boolean exists(String id) {
        return findById(id).isPresent();
    }

    public Teacher add(String id, String name, String subject, String email, String phone) {
        String cleanId = ValidationRules.clean(id);
        validateIdFormat(cleanId);
        if (exists(cleanId)) {
            throw new ValidationException("Teacher ID already exists: " + cleanId);
        }
        String cleanName = ValidationRules.clean(name);
        String cleanSubject = ValidationRules.clean(subject);
        String cleanEmail = ValidationRules.clean(email);
        String cleanPhone = ValidationRules.clean(phone);
        validateFields(cleanName, cleanSubject, cleanEmail, cleanPhone);

        Teacher teacher = new Teacher(cleanId, cleanName, cleanSubject, cleanEmail, cleanPhone);
        teachers.add(teacher);
        dao.save(new ArrayList<>(teachers));
        return teacher;
    }

    public void update(String id, String name, String subject, String email, String phone) {
        String cleanId = ValidationRules.clean(id);
        validateIdFormat(cleanId);
        Teacher teacher = findById(cleanId)
                .orElseThrow(() -> new ValidationException("Teacher not found: " + cleanId));
        String cleanName = ValidationRules.clean(name);
        String cleanSubject = ValidationRules.clean(subject);
        String cleanEmail = ValidationRules.clean(email);
        String cleanPhone = ValidationRules.clean(phone);
        validateFields(cleanName, cleanSubject, cleanEmail, cleanPhone);

        teacher.setName(cleanName);
        teacher.setSubject(cleanSubject);
        teacher.setEmail(cleanEmail);
        teacher.setPhone(cleanPhone);
        dao.save(new ArrayList<>(teachers));
    }

    public void delete(String id) {
        String cleanId = ValidationRules.clean(id);
        Teacher teacher = findById(cleanId)
                .orElseThrow(() -> new ValidationException("Teacher not found: " + cleanId));
        teachers.remove(teacher);
        dao.save(new ArrayList<>(teachers));
    }

    private static void validateIdFormat(String id) {
        if (id.isEmpty()) {
            throw new ValidationException("Teacher ID is required.");
        }
        if (!ValidationRules.ID.matcher(id).matches()) {
            throw new ValidationException("Teacher ID must be 2–12 characters (letters, digits, '_' or '-').");
        }
    }

    private static void validateFields(String name, String subject, String email, String phone) {
        if (name.isEmpty()) {
            throw new ValidationException("Name is required.");
        }
        if (name.length() < 2 || name.length() > 60) {
            throw new ValidationException("Name must be 2–60 characters.");
        }
        if (subject.isEmpty()) {
            throw new ValidationException("Subject is required.");
        }
        if (subject.length() < 2 || subject.length() > 60) {
            throw new ValidationException("Subject must be 2–60 characters.");
        }
        if (email.isEmpty()) {
            throw new ValidationException("Email is required.");
        }
        if (!ValidationRules.isValidEmail(email)) {
            throw new ValidationException(ValidationRules.EMAIL_MESSAGE);
        }
        if (!phone.isEmpty()) {
            int digits = ValidationRules.digitCount(phone);
            if (!ValidationRules.PHONE.matcher(phone).matches() || digits < 7 || digits > 15) {
                throw new ValidationException(PHONE_MESSAGE);
            }
        }
    }
}
