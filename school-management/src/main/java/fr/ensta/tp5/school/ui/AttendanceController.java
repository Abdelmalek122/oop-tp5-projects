package fr.ensta.tp5.school.ui;

import fr.ensta.tp5.school.app.AppContext;
import fr.ensta.tp5.school.model.Attendance;
import fr.ensta.tp5.school.model.AttendanceStatus;
import fr.ensta.tp5.school.model.Student;
import fr.ensta.tp5.school.service.AttendanceService;
import fr.ensta.tp5.school.service.ValidationException;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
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
import javafx.util.StringConverter;

import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

public class AttendanceController {

    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AppContext context;
    private final ObservableList<Attendance> allEntries;
    private final FilteredList<Attendance> filteredEntries;

    @FXML private HBox attendancePage;
    @FXML private Label formModeLabel;
    @FXML private Label formNote;
    @FXML private ComboBox<Student> studentCombo;
    @FXML private javafx.scene.control.DatePicker datePicker;
    @FXML private ComboBox<AttendanceStatus> statusCombo;
    @FXML private TextField noteField;
    @FXML private Button saveButton;
    @FXML private Button deleteButton;
    @FXML private TextField searchField;
    @FXML private Label countLabel;
    @FXML private Label placeholderLabel;
    @FXML private TableView<Attendance> attendanceTable;
    @FXML private TableColumn<Attendance, String> studentColumn;
    @FXML private TableColumn<Attendance, String> levelColumn;
    @FXML private TableColumn<Attendance, LocalDate> dateColumn;
    @FXML private TableColumn<Attendance, String> statusColumn;
    @FXML private TableColumn<Attendance, String> noteColumn;

    private Attendance editing;
    private boolean resetting;

    public AttendanceController(AppContext context) {
        this.context = context;
        allEntries = context.getAttendanceService().getEntries();
        filteredEntries = new FilteredList<>(allEntries, entry -> true);
    }

    @FXML
    private void initialize() {
        studentCombo.setItems(context.getStudentService().getStudents());
        studentCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Student student) {
                return student == null ? "" : student.getFullName() + " (" + student.getId() + ")";
            }

            @Override
            public Student fromString(String value) {
                return null;
            }
        });
        studentCombo.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Student student, boolean empty) {
                super.updateItem(student, empty);
                textProperty().unbind();
                setText(empty || student == null ? null : student.getFullName() + " (" + student.getId() + ")");
            }
        });
        statusCombo.setItems(FXCollections.observableArrayList(AttendanceStatus.values()));
        datePicker.setConverter(Cells.dayConverter());
        datePicker.setValue(LocalDate.now());

        attendanceTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        studentColumn.setCellValueFactory(cell -> {
            Attendance entry = cell.getValue();
            Optional<Student> found = context.getStudentService().findById(entry.getStudentId());
            if (found.isEmpty()) {
                return new SimpleStringProperty(entry.getStudentId());
            }
            Student student = found.get();
            return Bindings.concat(student.firstNameProperty(), " ", student.lastNameProperty(),
                    " (", student.idProperty(), ")");
        });
        levelColumn.setCellValueFactory(cell -> context.getStudentService().findById(cell.getValue().getStudentId())
                .map(student -> student.classLevelProperty())
                .orElseGet(() -> new SimpleStringProperty("—")));
        levelColumn.setCellFactory(column -> new BadgeCell<>(value -> "badge-level"));
        dateColumn.setCellValueFactory(cell -> cell.getValue().dateProperty());
        Cells.day(dateColumn, "—");
        statusColumn.setCellValueFactory(cell -> Bindings.createStringBinding(
                () -> cell.getValue().getStatus().getLabel(), cell.getValue().statusProperty()));
        statusColumn.setCellFactory(column -> new BadgeCell<>(this::statusClass));
        noteColumn.setCellValueFactory(cell -> cell.getValue().noteProperty());
        Cells.text(noteColumn, "cell-muted");
        attendanceTable.setItems(filteredEntries);

        searchField.textProperty().addListener((obs, old, value) -> applyFilter());
        attendanceTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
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
        countLabel.textProperty().bind(Bindings.createStringBinding(
                () -> "Showing " + filteredEntries.size() + " of " + allEntries.size(), filteredEntries, allEntries));
        placeholderLabel.textProperty().bind(Bindings.createStringBinding(
                this::placeholderText, filteredEntries, allEntries, searchField.textProperty()));
        allEntries.addListener((ListChangeListener<Attendance>) change -> attendanceTable.refresh());
        context.getStudentService().getStudents().addListener((ListChangeListener<Student>) change -> attendanceTable.refresh());
        applyMode();
    }

    public void onShown() {
        Student selected = studentCombo.getValue();
        if (selected != null) {
            Student refreshed = context.getStudentService().findById(selected.getId()).orElse(null);
            studentCombo.setValue(null);
            studentCombo.setValue(refreshed);
        }
        applyFilter();
        attendanceTable.refresh();
    }

    public void deleteAttendanceForStudent(String studentId) {
        context.getAttendanceService().deleteByStudent(studentId);
        if (editing != null && context.getAttendanceService().findById(editing.getId()).isEmpty()) {
            resetToNew();
        }
        applyFilter();
    }

    @FXML
    private void handleSave() {
        Student student = studentCombo.getValue();
        try {
            if (editing == null) {
                Attendance created = context.getAttendanceService().add(
                        student == null ? null : student.getId(), datePicker.getValue(), statusCombo.getValue(), noteField.getText());
                resetToNew();
                applyFilter();
                showNote("Attendance saved for " + student.getFullName() + " · " + created.getStatus().getLabel() + ".");
            } else {
                Attendance target = editing;
                context.getAttendanceService().update(target.getId(), datePicker.getValue(), statusCombo.getValue(), noteField.getText());
                resetToNew();
                applyFilter();
                showNote("Attendance updated for " + target.getStudentId() + ".");
            }
        } catch (ValidationException ex) {
            Dialogs.error(attendancePage, "Invalid attendance details", ex.getMessage());
        } catch (UncheckedIOException ex) {
            Dialogs.error(attendancePage, "Could not save attendance", "The CSV file could not be written.\n" + ex.getMessage());
        }
    }

    @FXML
    private void handleNew() {
        resetToNew();
        studentCombo.requestFocus();
    }

    @FXML
    private void handleDelete() {
        if (editing == null) {
            return;
        }
        Attendance target = editing;
        String studentName = context.getStudentService().findById(target.getStudentId())
                .map(Student::getFullName).orElse(target.getStudentId());
        if (!Dialogs.confirmDelete(attendancePage, "Delete attendance?",
                "Delete the " + target.getStatus().getLabel().toLowerCase(Locale.ROOT) + " record for " + studentName
                        + " on " + DISPLAY_DATE.format(target.getDate()) + "? This cannot be undone.",
                "Delete record")) {
            return;
        }
        try {
            context.getAttendanceService().delete(target.getId());
            resetToNew();
            applyFilter();
            showNote("Attendance record deleted.");
        } catch (ValidationException ex) {
            Dialogs.error(attendancePage, "Could not delete attendance", ex.getMessage());
        } catch (UncheckedIOException ex) {
            Dialogs.error(attendancePage, "Could not save attendance", "The CSV file could not be written.\n" + ex.getMessage());
        }
    }

    private void resetToNew() {
        resetting = true;
        attendanceTable.getSelectionModel().clearSelection();
        editing = null;
        clearFields();
        applyMode();
        hideNote();
        resetting = false;
    }

    private void clearFields() {
        studentCombo.setValue(null);
        datePicker.setValue(LocalDate.now());
        statusCombo.setValue(null);
        noteField.clear();
    }

    private void fillForm(Attendance entry) {
        studentCombo.setValue(context.getStudentService().findById(entry.getStudentId()).orElse(null));
        datePicker.setValue(entry.getDate());
        statusCombo.setValue(entry.getStatus());
        noteField.setText(entry.getNote());
    }

    private void applyMode() {
        boolean isEdit = editing != null;
        saveButton.setText(isEdit ? "Update attendance" : "Save attendance");
        deleteButton.setDisable(!isEdit);
        studentCombo.setDisable(isEdit);
        if (isEdit) {
            formModeLabel.setText("EDITING");
            if (!formModeLabel.getStyleClass().contains("editing")) {
                formModeLabel.getStyleClass().add("editing");
            }
        } else {
            formModeLabel.setText("NEW");
            formModeLabel.getStyleClass().remove("editing");
        }
    }

    private void applyFilter() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        filteredEntries.setPredicate(entry -> {
            if (query.isEmpty()) {
                return true;
            }
            if (contains(entry.getStudentId(), query) || contains(DISPLAY_DATE.format(entry.getDate()), query)
                    || contains(entry.getStatus().getLabel(), query) || contains(entry.getNote(), query)) {
                return true;
            }
            return context.getStudentService().findById(entry.getStudentId())
                    .map(student -> contains(student.getFullName(), query) || contains(student.getClassLevel(), query))
                    .orElse(false);
        });
    }

    private String placeholderText() {
        if (allEntries.isEmpty()) {
            return "No attendance recorded yet.\nUse the form on the left to mark a student's day.";
        }
        if (filteredEntries.isEmpty()) {
            return "No attendance matches \"" + searchField.getText().trim() + "\".\nTry a student, level, date or status.";
        }
        return "";
    }

    private String statusClass(String label) {
        return switch (label) {
            case "Present" -> "badge-present";
            case "Absent" -> "badge-absent";
            case "Late" -> "badge-late";
            default -> "badge-neutral";
        };
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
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
}
