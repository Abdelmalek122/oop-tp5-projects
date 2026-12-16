package fr.ensta.tp5.school.ui;

import fr.ensta.tp5.school.app.AppContext;
import fr.ensta.tp5.school.model.Teacher;
import fr.ensta.tp5.school.service.ValidationException;
import javafx.beans.binding.Bindings;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.UncheckedIOException;
import java.util.Locale;


public class TeachersController {

    private final AppContext context;
    private final ObservableList<Teacher> allTeachers;
    private final FilteredList<Teacher> filteredTeachers;

    @FXML private HBox teachersPage;
    @FXML private Label formModeLabel;
    @FXML private Label formNote;
    @FXML private TextField teacherIdField;
    @FXML private TextField teacherNameField;
    @FXML private TextField teacherSubjectField;
    @FXML private TextField teacherEmailField;
    @FXML private TextField teacherPhoneField;
    @FXML private Button teacherSaveButton;
    @FXML private Button teacherDeleteButton;
    @FXML private TextField teacherSearchField;
    @FXML private Label teacherCountLabel;
    @FXML private Label teacherPlaceholder;
    @FXML private TableView<Teacher> teacherTable;
    @FXML private TableColumn<Teacher, String> teacherIdColumn;
    @FXML private TableColumn<Teacher, String> teacherNameColumn;
    @FXML private TableColumn<Teacher, String> teacherSubjectColumn;
    @FXML private TableColumn<Teacher, String> teacherEmailColumn;
    @FXML private TableColumn<Teacher, String> teacherPhoneColumn;

    private Teacher editing;
    private boolean resetting;

    public TeachersController(AppContext context) {
        this.context = context;
        this.allTeachers = context.getTeacherService().getTeachers();
        this.filteredTeachers = new FilteredList<>(allTeachers, teacher -> true);
    }

    @FXML
    private void initialize() {
        teacherTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        teacherIdColumn.setCellValueFactory(cell -> cell.getValue().idProperty());
        Cells.text(teacherIdColumn, "cell-mono");
        teacherNameColumn.setCellValueFactory(cell -> cell.getValue().nameProperty());
        teacherSubjectColumn.setCellValueFactory(cell -> cell.getValue().subjectProperty());
        teacherEmailColumn.setCellValueFactory(cell -> cell.getValue().emailProperty());
        teacherPhoneColumn.setCellValueFactory(cell -> cell.getValue().phoneProperty());
        teacherPhoneColumn.setCellFactory(column -> new TableCell<>() {
            {
                getStyleClass().add("cell-mono");
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(item == null || item.isBlank() ? "—" : item);
                }
            }
        });
        teacherTable.setItems(filteredTeachers);

        teacherSearchField.textProperty().addListener((obs, old, text) -> applyFilter());
        teacherTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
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

        teacherCountLabel.textProperty().bind(Bindings.createStringBinding(
                () -> "Showing " + filteredTeachers.size() + " of " + allTeachers.size(),
                filteredTeachers, allTeachers));
        teacherPlaceholder.textProperty().bind(Bindings.createStringBinding(
                this::placeholderText, filteredTeachers, allTeachers, teacherSearchField.textProperty()));

        applyMode();
    }

    @FXML
    private void handleSave() {
        try {
            if (editing == null) {
                Teacher created = context.getTeacherService().add(
                        teacherIdField.getText(), teacherNameField.getText(), teacherSubjectField.getText(),
                        teacherEmailField.getText(), teacherPhoneField.getText());
                resetToNew();
                applyFilter();
                showNote("Teacher added: " + created.getName() + ".");
            } else {
                context.getTeacherService().update(
                        editing.getId(), teacherNameField.getText(), teacherSubjectField.getText(),
                        teacherEmailField.getText(), teacherPhoneField.getText());
                String name = editing.getName();
                resetToNew();
                applyFilter();
                showNote("Teacher updated: " + name + ".");
            }
        } catch (ValidationException ex) {
            Dialogs.error(teachersPage, "Invalid teacher details", ex.getMessage());
        } catch (UncheckedIOException ex) {
            Dialogs.error(teachersPage, "Could not save teachers", "The CSV file could not be written.\n" + ex.getMessage());
        }
    }

    @FXML
    private void handleNew() {
        resetToNew();
        teacherIdField.requestFocus();
    }

    @FXML
    private void handleDelete() {
        if (editing == null) {
            return;
        }
        Teacher target = editing;
        boolean confirmed = Dialogs.confirmDelete(teachersPage, "Delete teacher?",
                "Delete " + target.getName() + " (" + target.getId() + ")?\n"
                        + "This removes the teacher's record from the directory. This cannot be undone.",
                "Delete teacher");
        if (!confirmed) {
            return;
        }
        try {
            context.getTeacherService().delete(target.getId());
            resetToNew();
            applyFilter();
            showNote("Teacher deleted: " + target.getName() + ".");
        } catch (ValidationException ex) {
            Dialogs.error(teachersPage, "Could not delete teacher", ex.getMessage());
        } catch (UncheckedIOException ex) {
            Dialogs.error(teachersPage, "Could not save teachers", "The CSV file could not be written.\n" + ex.getMessage());
        }
    }

    private void resetToNew() {
        resetting = true;
        teacherTable.getSelectionModel().clearSelection();
        editing = null;
        clearFields();
        applyMode();
        hideNote();
        resetting = false;
    }

    private void clearFields() {
        teacherIdField.clear();
        teacherNameField.clear();
        teacherSubjectField.clear();
        teacherEmailField.clear();
        teacherPhoneField.clear();
    }

    private void fillForm(Teacher teacher) {
        teacherIdField.setText(teacher.getId());
        teacherNameField.setText(teacher.getName());
        teacherSubjectField.setText(teacher.getSubject());
        teacherEmailField.setText(teacher.getEmail());
        teacherPhoneField.setText(teacher.getPhone());
    }

    private void applyMode() {
        boolean isEdit = editing != null;
        teacherSaveButton.setText(isEdit ? "Update teacher" : "Add teacher");
        teacherDeleteButton.setDisable(!isEdit);
        teacherIdField.setEditable(!isEdit);
        teacherIdField.setPromptText(isEdit ? "Locked while editing" : "e.g. T2024-01");
        toggleStyle(teacherIdField, "locked", isEdit);
        toggleStyle(formModeLabel, "editing", isEdit);
        formModeLabel.setText(isEdit ? "EDITING" : "NEW");
    }

    private void applyFilter() {
        String query = normalizedQuery();
        filteredTeachers.setPredicate(teacher -> query.isEmpty() || matches(teacher, query));
    }

    private String normalizedQuery() {
        String text = teacherSearchField.getText();
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean matches(Teacher teacher, String query) {
        return contains(teacher.getId(), query)
                || contains(teacher.getName(), query)
                || contains(teacher.getSubject(), query)
                || contains(teacher.getEmail(), query)
                || contains(teacher.getPhone(), query);
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private String placeholderText() {
        if (allTeachers.isEmpty()) {
            return "No teachers yet.\nAdd the first teacher with the form on the left.";
        }
        if (filteredTeachers.isEmpty()) {
            String query = teacherSearchField.getText() == null ? "" : teacherSearchField.getText().trim();
            return "No teachers match \"" + query + "\".\nTry another name, ID, subject or email.";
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
