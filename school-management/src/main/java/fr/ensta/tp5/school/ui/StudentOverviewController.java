package fr.ensta.tp5.school.ui;

import fr.ensta.tp5.school.app.AppContext;
import fr.ensta.tp5.school.model.Attendance;
import fr.ensta.tp5.school.model.Grade;
import fr.ensta.tp5.school.model.Student;
import fr.ensta.tp5.school.service.StudentOverviewService;
import fr.ensta.tp5.school.service.ValidationException;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

public class StudentOverviewController {

    private final AppContext context;
    private final ObservableList<SubjectRow> subjectRows = FXCollections.observableArrayList();
    private final ObservableList<StudentOverviewService.TimelineEvent> timelineRows = FXCollections.observableArrayList();

    @FXML private VBox overviewPage;
    @FXML private ComboBox<Student> studentCombo;
    @FXML private javafx.scene.control.DatePicker fromDatePicker;
    @FXML private javafx.scene.control.DatePicker throughDatePicker;
    @FXML private Label averageLabel;
    @FXML private Label averageCaption;
    @FXML private Label gradeCountLabel;
    @FXML private Label attendanceRateLabel;
    @FXML private Label attendanceCaption;
    @FXML private Label absenceCountLabel;
    @FXML private Label absenceCaption;
    @FXML private TableView<SubjectRow> subjectTable;
    @FXML private TableColumn<SubjectRow, String> subjectColumn;
    @FXML private TableColumn<SubjectRow, Double> subjectAverageColumn;
    @FXML private TableColumn<SubjectRow, String> subjectResultColumn;
    @FXML private Label timelineSubtitle;
    @FXML private Label timelineCountLabel;
    @FXML private Label timelinePlaceholder;
    @FXML private TableView<StudentOverviewService.TimelineEvent> timelineTable;
    @FXML private TableColumn<StudentOverviewService.TimelineEvent, String> timelineDateColumn;
    @FXML private TableColumn<StudentOverviewService.TimelineEvent, String> timelineTypeColumn;
    @FXML private TableColumn<StudentOverviewService.TimelineEvent, String> timelineDetailColumn;

    public StudentOverviewController(AppContext context) {
        this.context = context;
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
                setText(empty || student == null ? null : student.getFullName() + " (" + student.getId() + ")");
            }
        });
        fromDatePicker.setConverter(Cells.dayConverter());
        throughDatePicker.setConverter(Cells.dayConverter());

        subjectColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().subject()));
        subjectAverageColumn.setCellValueFactory(cell -> javafx.beans.binding.Bindings.createObjectBinding(
                () -> cell.getValue().average()));
        subjectAverageColumn.setCellFactory(column -> new TableCell<>() {
            {
                getStyleClass().add("cell-mono");
            }

            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : Cells.average(value));
            }
        });
        subjectResultColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().average() >= 10.0 ? "PASS" : "BELOW 10"));
        subjectResultColumn.setCellFactory(column -> new BadgeCell<>(value ->
                "PASS".equals(value) ? "badge-pass" : "badge-fail"));
        subjectTable.setItems(subjectRows);
        timelineDateColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().date() == null ? "Date not recorded" : Cells.DAY_FORMAT.format(cell.getValue().date())));
        timelineTypeColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().kind() == StudentOverviewService.EventKind.GRADE ? "Grade" : "Attendance"));
        timelineTypeColumn.setCellFactory(column -> new BadgeCell<>(value -> "badge-neutral"));
        timelineDetailColumn.setCellValueFactory(cell -> new SimpleStringProperty(formatEvent(cell.getValue())));
        timelineTable.setItems(timelineRows);

        studentCombo.valueProperty().addListener((obs, old, selected) -> refreshReport());
        context.getStudentService().getStudents().addListener((ListChangeListener<Student>) change -> {
            Student selected = studentCombo.getValue();
            if (selected != null && context.getStudentService().findById(selected.getId()).isEmpty()) {
                studentCombo.setValue(null);
            } else {
                refreshReport();
            }
        });
        context.getGradeService().getGrades().addListener((ListChangeListener<Grade>) change -> refreshReport());
        context.getAttendanceService().getEntries().addListener((ListChangeListener<Attendance>) change -> refreshReport());
        timelineCountLabel.textProperty().bind(Bindings.createStringBinding(
                () -> timelineRows.size() + (timelineRows.size() == 1 ? " record" : " records"), timelineRows));
        timelinePlaceholder.textProperty().bind(Bindings.createStringBinding(
                () -> studentCombo.getValue() == null
                        ? "Choose a student to see their history."
                        : timelineRows.isEmpty() ? "No grades or attendance in this date range." : "",
                timelineRows, studentCombo.valueProperty()));
        showEmpty();
    }

    public void onShown() {
        Student selected = studentCombo.getValue();
        if (selected != null) {
            studentCombo.setValue(context.getStudentService().findById(selected.getId()).orElse(null));
        }
        refreshReport();
    }

    @FXML
    private void handleApplyDates() {
        refreshReport();
    }

    @FXML
    private void handleClearDates() {
        fromDatePicker.setValue(null);
        throughDatePicker.setValue(null);
        refreshReport();
    }

    private void refreshReport() {
        Student selected = studentCombo.getValue();
        if (selected == null) {
            showEmpty();
            return;
        }
        try {
            StudentOverviewService.StudentReport report = context.getStudentOverviewService().reportFor(
                    selected.getId(), fromDatePicker.getValue(), throughDatePicker.getValue());
            update(report);
        } catch (ValidationException ex) {
            Dialogs.error(overviewPage, "Invalid date range", ex.getMessage());
        }
    }

    private void update(StudentOverviewService.StudentReport report) {
        averageLabel.setText(Double.isNaN(report.averageScore()) ? "— / 20"
                : Cells.average(report.averageScore()) + " / 20");
        averageCaption.setText(Double.isNaN(report.averageScore()) ? "No marks recorded"
                : report.isPassing() ? "Overall average is passing" : "Overall average is below 10");
        gradeCountLabel.setText(String.valueOf(report.gradeCount()));
        attendanceRateLabel.setText(Double.isNaN(report.attendanceRatePercent()) ? "—"
                : String.format(Locale.ROOT, "%.0f%%", report.attendanceRatePercent()));
        attendanceCaption.setText(report.attendanceCount() == 0 ? "No attendance records"
                : report.presentCount() + " present · " + report.lateCount() + " late · "
                + report.excusedCount() + " excused");
        absenceCountLabel.setText(String.valueOf(report.absentCount()));
        absenceCaption.setText("Late: " + report.lateCount() + " · Excused: " + report.excusedCount());

        subjectRows.setAll(report.subjectAverages().entrySet().stream()
                .map(entry -> new SubjectRow(entry.getKey(), entry.getValue())).toList());
        timelineRows.setAll(report.timeline());
        timelineSubtitle.setText(report.student().getFullName() + " · newest first · marks by entry date");
        subjectTable.refresh();
        timelineTable.refresh();
    }

    private void showEmpty() {
        averageLabel.setText("— / 20");
        averageCaption.setText("Select a student");
        gradeCountLabel.setText("—");
        attendanceRateLabel.setText("—");
        attendanceCaption.setText("Select a student");
        absenceCountLabel.setText("—");
        absenceCaption.setText("Late: — · Excused: —");
        subjectRows.clear();
        timelineRows.clear();
        timelineSubtitle.setText("Grade entry date and attendance date, newest first.");
    }

    private static String formatEvent(StudentOverviewService.TimelineEvent event) {
        if (event.kind() == StudentOverviewService.EventKind.GRADE) {
            return event.title() + " · " + Cells.score(event.score()) + " / 20 · " + event.detail();
        }
        return event.title() + (event.detail() == null || event.detail().isBlank()
                ? "" : " · " + event.detail());
    }

    private record SubjectRow(String subject, double average) {
    }
}
