package fr.ensta.tp5.school.ui;

import fr.ensta.tp5.school.app.AppContext;
import fr.ensta.tp5.school.model.Grade;
import fr.ensta.tp5.school.model.Student;
import fr.ensta.tp5.school.service.GradeService;
import fr.ensta.tp5.school.service.ValidationException;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;


public class GradesController {

    private static final List<String> DEFAULT_SUBJECTS = List.of(
            "Mathematics", "Physics", "Chemistry", "Computer Science",
            "English", "French", "History", "Economics");

    private final AppContext context;
    private final ObservableList<Grade> allGrades;
    private final FilteredList<Grade> filteredGrades;
    private final ObservableList<String> subjectSuggestions = FXCollections.observableArrayList();
    private final ChangeListener<Object> gradeWatcher = (obs, old, value) -> refreshAverage();

    @FXML private HBox gradesPage;
    @FXML private Label formModeLabel;
    @FXML private Label formNote;
    @FXML private Label gradeIdHint;
    @FXML private ComboBox<Student> gradeStudentCombo;
    @FXML private ComboBox<String> gradeSubjectCombo;
    @FXML private TextField gradeScoreField;
    @FXML private Button gradeSaveButton;
    @FXML private Button gradeDeleteButton;
    @FXML private TextField gradeSearchField;
    @FXML private Label gradeCountLabel;
    @FXML private Label gradePlaceholder;
    @FXML private TableView<Grade> gradeTable;
    @FXML private TableColumn<Grade, String> gradeStudentColumn;
    @FXML private TableColumn<Grade, String> gradeSubjectColumn;
    @FXML private TableColumn<Grade, Double> gradeScoreColumn;
    @FXML private TableColumn<Grade, String> gradeResultColumn;
    @FXML private Label averageTitle;
    @FXML private Label averageCaption;
    @FXML private Label averageValue;
    @FXML private Label averageBadge;

    private Grade editing;
    private boolean resetting;

    public GradesController(AppContext context) {
        this.context = context;
        this.allGrades = context.getGradeService().getGrades();
        this.filteredGrades = new FilteredList<>(allGrades, grade -> true);
    }

    @FXML
    private void initialize() {
        subjectSuggestions.addAll(DEFAULT_SUBJECTS);
        for (Grade grade : allGrades) {
            rememberSubject(grade.getSubject());
        }
        gradeSubjectCombo.setItems(subjectSuggestions);
        gradeSubjectCombo.setEditable(true);

        gradeStudentCombo.setItems(context.getStudentService().getStudents());
        gradeStudentCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Student student) {
                return student == null ? "" : student.getFullName() + " (" + student.getId() + ")";
            }

            @Override
            public Student fromString(String text) {
                return null;
            }
        });
        gradeStudentCombo.setCellFactory(list -> studentCell());
        gradeStudentCombo.valueProperty().addListener((obs, old, student) -> refreshAverage());

        gradeTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        gradeStudentColumn.setCellValueFactory(cell -> {
            Grade grade = cell.getValue();
            Optional<Student> student = context.getStudentService().findById(grade.getStudentId());
            if (student.isEmpty()) {
                return new SimpleStringProperty(grade.getStudentId());
            }
            Student found = student.get();
            return Bindings.concat(found.firstNameProperty(), " ", found.lastNameProperty(),
                    " (", found.idProperty(), ")");
        });
        gradeSubjectColumn.setCellValueFactory(cell -> cell.getValue().subjectProperty());
        gradeScoreColumn.setCellValueFactory(cell -> cell.getValue().scoreProperty());
        gradeScoreColumn.setCellFactory(column -> new TableCell<>() {
            {
                getStyleClass().addAll("cell-mono", "cell-score");
            }

            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : Cells.score(item));
            }
        });
        gradeResultColumn.setCellValueFactory(cell -> Bindings.createStringBinding(
                () -> cell.getValue().passed() ? "PASS" : "FAIL", cell.getValue().scoreProperty()));
        gradeResultColumn.setCellFactory(column -> new BadgeCell<>(
                value -> "PASS".equals(value) ? "badge-pass" : "badge-fail"));
        gradeTable.setItems(filteredGrades);

        gradeSearchField.textProperty().addListener((obs, old, text) -> applyFilter());
        gradeTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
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

        gradeCountLabel.textProperty().bind(Bindings.createStringBinding(
                () -> "Showing " + filteredGrades.size() + " of " + allGrades.size(),
                filteredGrades, allGrades));
        gradePlaceholder.textProperty().bind(Bindings.createStringBinding(
                this::placeholderText, filteredGrades, allGrades, gradeSearchField.textProperty()));

        for (Grade grade : allGrades) {
            watch(grade);
        }
        allGrades.addListener((ListChangeListener<Grade>) change -> {
            while (change.next()) {
                for (Grade grade : change.getAddedSubList()) {
                    watch(grade);
                }
                for (Grade grade : change.getRemoved()) {
                    unwatch(grade);
                }
            }
            refreshAverage();
        });

        applyMode();
        refreshAverage();
    }

    
    public void onShown() {
        Student current = gradeStudentCombo.getValue();
        if (current != null) {
            Student refreshed = context.getStudentService().findById(current.getId()).orElse(null);
            gradeStudentCombo.setValue(null);
            gradeStudentCombo.setValue(refreshed);
        }
        applyFilter();
        refreshAverage();
        gradeTable.refresh();
    }

    
    public void deleteGradesForStudent(String studentId) {
        context.getGradeService().deleteByStudent(studentId);
        Student selected = gradeStudentCombo.getValue();
        if (selected != null && context.getStudentService().findById(selected.getId()).isEmpty()) {
            gradeStudentCombo.setValue(null);
        }
        if (editing != null && context.getGradeService().findById(editing.getId()).isEmpty()) {
            resetToNew();
        }
        applyFilter();
        refreshAverage();
    }

    @FXML
    private void handleSave() {
        Student student = gradeStudentCombo.getValue();
        if (student == null) {
            Dialogs.error(gradesPage, "Invalid grade details", "Student is required.");
            return;
        }
        try {
            double score = GradeService.parseScore(gradeScoreField.getText());
            String subject = gradeSubjectCombo.getEditor().getText();
            if (editing == null) {
                Grade created = context.getGradeService().add(student.getId(), subject, score);
                rememberSubject(created.getSubject());
                resetToNew();
                applyFilter();
                showNote("Grade added — " + created.getId() + ".");
            } else {
                String gradeId = editing.getId();
                context.getGradeService().update(gradeId, student.getId(), subject, score);
                rememberSubject(editing.getSubject());
                resetToNew();
                applyFilter();
                showNote("Grade updated — " + gradeId + ".");
            }
        } catch (ValidationException ex) {
            Dialogs.error(gradesPage, "Invalid grade details", ex.getMessage());
        } catch (UncheckedIOException ex) {
            Dialogs.error(gradesPage, "Could not save grades", "The CSV file could not be written.\n" + ex.getMessage());
        }
    }

    @FXML
    private void handleNew() {
        resetToNew();
        gradeStudentCombo.requestFocus();
    }

    @FXML
    private void handleDelete() {
        if (editing == null) {
            return;
        }
        Grade target = editing;
        Student student = context.getStudentService().findById(target.getStudentId()).orElse(null);
        String studentLabel = student == null
                ? target.getStudentId()
                : student.getFullName() + " (" + student.getId() + ")";
        boolean confirmed = Dialogs.confirmDelete(gradesPage, "Delete grade?",
                "Delete " + target.getSubject() + " " + Cells.score(target.getScore()) + "/20 for "
                        + studentLabel + " [" + target.getId() + "]?\nThis cannot be undone.",
                "Delete grade");
        if (!confirmed) {
            return;
        }
        try {
            context.getGradeService().delete(target.getId());
            resetToNew();
            applyFilter();
            showNote("Grade deleted — " + target.getId() + ".");
        } catch (ValidationException ex) {
            Dialogs.error(gradesPage, "Could not delete grade", ex.getMessage());
        } catch (UncheckedIOException ex) {
            Dialogs.error(gradesPage, "Could not save grades", "The CSV file could not be written.\n" + ex.getMessage());
        }
    }

    private void resetToNew() {
        resetting = true;
        gradeTable.getSelectionModel().clearSelection();
        editing = null;
        clearFields();
        applyMode();
        hideNote();
        resetting = false;
    }

    private void clearFields() {
        gradeStudentCombo.setValue(null);
        gradeSubjectCombo.setValue(null);
        gradeSubjectCombo.getEditor().clear();
        gradeScoreField.clear();
    }

    private void fillForm(Grade grade) {
        Student student = context.getStudentService().findById(grade.getStudentId()).orElse(null);
        gradeStudentCombo.setValue(student);
        gradeSubjectCombo.setValue(grade.getSubject());
        gradeSubjectCombo.getEditor().setText(grade.getSubject());
        gradeScoreField.setText(Cells.score(grade.getScore()));
    }

    private void applyMode() {
        boolean isEdit = editing != null;
        gradeSaveButton.setText(isEdit ? "Update grade" : "Add grade");
        gradeDeleteButton.setDisable(!isEdit);
        toggleStyle(formModeLabel, "editing", isEdit);
        formModeLabel.setText(isEdit ? "EDITING" : "NEW");
        gradeIdHint.setText(isEdit
                ? "Editing " + editing.getId() + " · grade IDs are generated automatically"
                : "Grade ID is generated automatically (G001, G002, …)");
    }

    private void refreshAverage() {
        Student selected = gradeStudentCombo.getValue();
        Student student = selected == null ? null
                : context.getStudentService().findById(selected.getId()).orElse(null);
        if (student == null) {
            averageTitle.setText("Student average");
            averageCaption.setText("Select a student in the form to see their average and pass status.");
            averageValue.setText("— / 20");
            styleBadge("NO STUDENT", "badge-neutral");
            return;
        }

        GradeService gradeService = context.getGradeService();
        double average = gradeService.averageFor(student.getId());
        int count = 0;
        for (Grade grade : gradeService.getGrades()) {
            if (grade.getStudentId().equals(student.getId())) {
                count++;
            }
        }
        averageTitle.setText("Average for " + student.getFullName());
        if (Double.isNaN(average)) {
            averageCaption.setText("No grades recorded yet for " + student.getId() + ".");
            averageValue.setText("— / 20");
            styleBadge("NO GRADES", "badge-neutral");
        } else {
            averageCaption.setText("Based on " + count + (count == 1 ? " grade" : " grades")
                    + " · rounded to two decimals");
            averageValue.setText(Cells.average(average) + " / 20");
            boolean pass = average >= GradeService.PASS_MARK;
            styleBadge(pass ? "PASS" : "FAIL", pass ? "badge-pass" : "badge-fail");
        }
    }

    private void styleBadge(String text, String styleClass) {
        averageBadge.setText(text);
        averageBadge.getStyleClass().removeAll("badge-pass", "badge-fail", "badge-neutral");
        averageBadge.getStyleClass().add(styleClass);
    }

    private ListCell<Student> studentCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Student student, boolean empty) {
                super.updateItem(student, empty);
                textProperty().unbind();
                if (empty || student == null) {
                    setText(null);
                } else {
                    textProperty().bind(Bindings.concat(student.firstNameProperty(), " ",
                            student.lastNameProperty(), " (", student.idProperty(), ")"));
                }
            }
        };
    }

    private void rememberSubject(String subject) {
        String cleaned = subject == null ? "" : subject.trim();
        if (cleaned.isEmpty()) {
            return;
        }
        for (String existing : subjectSuggestions) {
            if (existing.equalsIgnoreCase(cleaned)) {
                return;
            }
        }
        subjectSuggestions.add(cleaned);
    }

    private void watch(Grade grade) {
        grade.scoreProperty().addListener(gradeWatcher);
        grade.studentIdProperty().addListener(gradeWatcher);
    }

    private void unwatch(Grade grade) {
        grade.scoreProperty().removeListener(gradeWatcher);
        grade.studentIdProperty().removeListener(gradeWatcher);
    }

    private void applyFilter() {
        String query = normalizedQuery();
        filteredGrades.setPredicate(grade -> query.isEmpty() || matches(grade, query));
    }

    private String normalizedQuery() {
        String text = gradeSearchField.getText();
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }

    private boolean matches(Grade grade, String query) {
        if (contains(grade.getSubject(), query) || contains(grade.getStudentId(), query)) {
            return true;
        }
        Student student = context.getStudentService().findById(grade.getStudentId()).orElse(null);
        return student != null && (contains(student.getFirstName(), query)
                || contains(student.getLastName(), query)
                || contains(student.getFullName(), query));
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private String placeholderText() {
        if (allGrades.isEmpty()) {
            return "No grades recorded yet.\nUse the form on the left to add the first grade.";
        }
        if (filteredGrades.isEmpty()) {
            String query = gradeSearchField.getText() == null ? "" : gradeSearchField.getText().trim();
            return "No grades match \"" + query + "\".\nTry a student name, student ID or subject.";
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
