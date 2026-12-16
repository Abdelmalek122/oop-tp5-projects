package fr.ensta.tp5.school.ui;

import fr.ensta.tp5.school.app.AppContext;
import fr.ensta.tp5.school.model.Student;
import fr.ensta.tp5.school.service.StudentService;
import fr.ensta.tp5.school.service.ValidationException;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.function.Consumer;


public class StudentsController {

    private final AppContext context;
    private final ObservableList<Student> allStudents;
    private final FilteredList<Student> filteredStudents;

    @FXML private HBox studentsPage;
    @FXML private Label formModeLabel;
    @FXML private Label formNote;
    @FXML private TextField studentIdField;
    @FXML private TextField studentFirstNameField;
    @FXML private TextField studentLastNameField;
    @FXML private DatePicker studentDobPicker;
    @FXML private TextField studentEmailField;
    @FXML private ComboBox<String> studentLevelCombo;
    @FXML private Button studentSaveButton;
    @FXML private Button studentDeleteButton;
    @FXML private TextField studentSearchField;
    @FXML private Label studentCountLabel;
    @FXML private Label studentPlaceholder;
    @FXML private TableView<Student> studentTable;
    @FXML private TableColumn<Student, String> studentIdColumn;
    @FXML private TableColumn<Student, String> studentNameColumn;
    @FXML private TableColumn<Student, String> studentLevelColumn;
    @FXML private TableColumn<Student, LocalDate> studentDobColumn;
    @FXML private TableColumn<Student, String> studentEmailColumn;

    private Student editing;
    private boolean resetting;
    private Consumer<String> onStudentDeleted = id -> { };

    public StudentsController(AppContext context) {
        this.context = context;
        this.allStudents = context.getStudentService().getStudents();
        this.filteredStudents = new FilteredList<>(allStudents, student -> true);
    }

    
    public void setOnStudentDeleted(Consumer<String> listener) {
        this.onStudentDeleted = listener == null ? id -> { } : listener;
    }

    @FXML
    private void initialize() {
        studentLevelCombo.setItems(FXCollections.observableArrayList(StudentService.LEVELS));
        studentDobPicker.setConverter(Cells.dayConverter());

        studentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        studentIdColumn.setCellValueFactory(cell -> cell.getValue().idProperty());
        Cells.text(studentIdColumn, "cell-mono");
        studentNameColumn.setCellValueFactory(cell ->
                Bindings.concat(cell.getValue().firstNameProperty(), " ", cell.getValue().lastNameProperty()));
        studentLevelColumn.setCellValueFactory(cell -> cell.getValue().classLevelProperty());
        studentLevelColumn.setCellFactory(column -> new BadgeCell<>(value -> "badge-level"));
        studentDobColumn.setCellValueFactory(cell -> cell.getValue().dateOfBirthProperty());
        Cells.day(studentDobColumn, "—");
        studentEmailColumn.setCellValueFactory(cell -> cell.getValue().emailProperty());
        studentTable.setItems(filteredStudents);

        studentSearchField.textProperty().addListener((obs, old, text) -> applyFilter());
        studentTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (resetting) {
                return;
            }
            hideNote();
            if (selected == null) {
                editing = null;
                clearFields();
            } else {
                editing = selected;
                fillForm(selected);
            }
            applyMode();
        });

        studentCountLabel.textProperty().bind(Bindings.createStringBinding(
                () -> "Showing " + filteredStudents.size() + " of " + allStudents.size(),
                filteredStudents, allStudents));
        studentPlaceholder.textProperty().bind(Bindings.createStringBinding(
                this::placeholderText, filteredStudents, allStudents, studentSearchField.textProperty()));

        applyMode();
    }

    @FXML
    private void handleSave() {
        try {
            if (editing == null) {
                Student created = context.getStudentService().add(
                        studentIdField.getText(), studentFirstNameField.getText(), studentLastNameField.getText(),
                        studentDobPicker.getValue(), studentEmailField.getText(), studentLevelCombo.getValue());
                resetToNew();
                applyFilter();
                showNote("Student added: " + created.getFullName() + ".");
            } else {
                context.getStudentService().update(
                        editing.getId(), studentFirstNameField.getText(), studentLastNameField.getText(),
                        studentDobPicker.getValue(), studentEmailField.getText(), studentLevelCombo.getValue());
                String name = editing.getFullName();
                resetToNew();
                applyFilter();
                showNote("Student updated: " + name + ".");
            }
        } catch (ValidationException ex) {
            Dialogs.error(studentsPage, "Invalid student details", ex.getMessage());
        } catch (UncheckedIOException ex) {
            Dialogs.error(studentsPage, "Could not save students", "The CSV file could not be written.\n" + ex.getMessage());
        }
    }

    @FXML
    private void handleNew() {
        resetToNew();
        studentIdField.requestFocus();
    }

    @FXML
    private void handleDelete() {
        if (editing == null) {
            return;
        }
        Student target = editing;
        boolean confirmed = Dialogs.confirmDelete(studentsPage, "Delete student?",
                "Delete " + target.getFullName() + " (" + target.getId() + ")?\n"
                        + "All grades recorded for this student will also be removed. This cannot be undone.",
                "Delete student");
        if (!confirmed) {
            return;
        }
        try {
            context.getStudentService().delete(target.getId());
            onStudentDeleted.accept(target.getId());
            resetToNew();
            applyFilter();
            showNote("Student deleted: " + target.getFullName() + ".");
        } catch (ValidationException ex) {
            Dialogs.error(studentsPage, "Could not delete student", ex.getMessage());
        } catch (UncheckedIOException ex) {
            Dialogs.error(studentsPage, "Could not save students", "The CSV file could not be written.\n" + ex.getMessage());
        }
    }

    private void resetToNew() {
        resetting = true;
        studentTable.getSelectionModel().clearSelection();
        editing = null;
        clearFields();
        applyMode();
        hideNote();
        resetting = false;
    }

    private void clearFields() {
        studentIdField.clear();
        studentFirstNameField.clear();
        studentLastNameField.clear();
        studentDobPicker.setValue(null);
        studentDobPicker.getEditor().clear();
        studentEmailField.clear();
        studentLevelCombo.setValue(null);
    }

    private void fillForm(Student student) {
        studentIdField.setText(student.getId());
        studentFirstNameField.setText(student.getFirstName());
        studentLastNameField.setText(student.getLastName());
        studentDobPicker.setValue(student.getDateOfBirth());
        studentEmailField.setText(student.getEmail());
        studentLevelCombo.setValue(student.getClassLevel());
    }

    private void applyMode() {
        boolean isEdit = editing != null;
        studentSaveButton.setText(isEdit ? "Update student" : "Add student");
        studentDeleteButton.setDisable(!isEdit);
        studentIdField.setEditable(!isEdit);
        studentIdField.setPromptText(isEdit ? "Locked while editing" : "e.g. S2024-01");
        toggleStyle(studentIdField, "locked", isEdit);
        toggleStyle(formModeLabel, "editing", isEdit);
        formModeLabel.setText(isEdit ? "EDITING" : "NEW");
    }

    private void applyFilter() {
        String query = normalizedQuery();
        filteredStudents.setPredicate(student -> query.isEmpty() || matches(student, query));
    }

    private String normalizedQuery() {
        String text = studentSearchField.getText();
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean matches(Student student, String query) {
        return contains(student.getId(), query)
                || contains(student.getFirstName(), query)
                || contains(student.getLastName(), query)
                || contains(student.getFullName(), query)
                || contains(student.getEmail(), query)
                || contains(student.getClassLevel(), query);
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private String placeholderText() {
        if (allStudents.isEmpty()) {
            return "No students yet.\nAdd the first student with the form on the left.";
        }
        if (filteredStudents.isEmpty()) {
            String query = studentSearchField.getText() == null ? "" : studentSearchField.getText().trim();
            return "No students match \"" + query + "\".\nTry another name, ID, level or email.";
        }
        return "";
    }

    private void showNote(String message) {
        formNote.setText(message);
        formNote.setVisible(true);
        formNote.setManaged(true);
    }

    private void hideNote() {
        formNote.setText("");
        formNote.setVisible(false);
        formNote.setManaged(false);
    }

    private static void toggleStyle(Node node, String styleClass, boolean present) {
        if (present) {
            if (!node.getStyleClass().contains(styleClass)) {
                node.getStyleClass().add(styleClass);
            }
        } else {
            node.getStyleClass().remove(styleClass);
        }
    }
}
