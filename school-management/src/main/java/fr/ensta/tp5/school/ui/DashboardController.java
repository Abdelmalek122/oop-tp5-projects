package fr.ensta.tp5.school.ui;

import fr.ensta.tp5.school.app.AppContext;
import fr.ensta.tp5.school.model.Grade;
import fr.ensta.tp5.school.model.Student;
import fr.ensta.tp5.school.model.Teacher;
import fr.ensta.tp5.school.model.Attendance;
import fr.ensta.tp5.school.service.AttendanceService;
import fr.ensta.tp5.school.service.StudentService;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.time.LocalDate;


public class DashboardController {

    private final AppContext context;
    private final Map<String, Label> levelCountLabels = new LinkedHashMap<>();
    private final Map<String, ProgressBar> levelBars = new LinkedHashMap<>();

    @FXML private VBox dashboardPage;
    @FXML private Label studentCountLabel;
    @FXML private Label teacherCountLabel;
    @FXML private Label gradeCountLabel;
    @FXML private Label passRateLabel;
    @FXML private Label passRateCaption;
    @FXML private Label attendanceRateLabel;
    @FXML private Label attendanceCaption;
    @FXML private VBox levelRowsBox;
    @FXML private Label healthAverageLabel;
    @FXML private Label healthSummaryLabel;
    @FXML private Label healthPassingLabel;
    @FXML private Label healthFailingLabel;
    @FXML private Label healthEmptyLabel;
    @FXML private ProgressBar passRateBar;

    public DashboardController(AppContext context) {
        this.context = context;
    }

    @FXML
    private void initialize() {
        buildLevelRows();

        context.getStudentService().getStudents().addListener((ListChangeListener<Student>) change -> update());
        context.getTeacherService().getTeachers().addListener((ListChangeListener<Teacher>) change -> update());
        context.getGradeService().getGrades().addListener((ListChangeListener<Grade>) change -> update());
        context.getAttendanceService().getEntries().addListener((ListChangeListener<Attendance>) change -> update());

        update();
    }

    
    public void onShown() {
        update();
    }

    private void buildLevelRows() {
        for (String level : StudentService.LEVELS) {
            Label badge = new Label(level);
            badge.getStyleClass().addAll("badge", "badge-level");
            badge.setMinWidth(42);
            ProgressBar bar = new ProgressBar(0);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.getStyleClass().add("level-bar");
            HBox.setHgrow(bar, Priority.ALWAYS);
            Label count = new Label("0");
            count.getStyleClass().add("level-count");
            count.setMinWidth(82);
            count.setAlignment(Pos.CENTER_RIGHT);
            HBox row = new HBox(12, badge, bar, count);
            row.setAlignment(Pos.CENTER_LEFT);
            levelRowsBox.getChildren().add(row);
            levelCountLabels.put(level, count);
            levelBars.put(level, bar);
        }
    }

    private void update() {
        int studentCount = context.getStudentService().getStudents().size();
        int teacherCount = context.getTeacherService().getTeachers().size();
        int gradeCount = context.getGradeService().getGrades().size();

        studentCountLabel.setText(String.valueOf(studentCount));
        teacherCountLabel.setText(String.valueOf(teacherCount));
        gradeCountLabel.setText(String.valueOf(gradeCount));

        updateGrades(gradeCount);
        updateAttendance();
        updateLevels(studentCount);
    }

    private void updateAttendance() {
        AttendanceService.DailySummary summary = context.getAttendanceService().summaryFor(LocalDate.now());
        if (summary.total() == 0) {
            attendanceRateLabel.setText("—");
            attendanceCaption.setText("No attendance recorded today");
            return;
        }
        attendanceRateLabel.setText(summary.attendanceRatePercent() + "%");
        attendanceCaption.setText((summary.present() + summary.late()) + " present or late · "
                + summary.absent() + " absent · " + summary.excused() + " excused");
    }

    private void updateGrades(int gradeCount) {
        int passing = 0;
        BigDecimal sum = BigDecimal.ZERO;
        for (Grade grade : context.getGradeService().getGrades()) {
            if (grade.passed()) {
                passing++;
            }
            sum = sum.add(BigDecimal.valueOf(grade.getScore()));
        }
        int failing = gradeCount - passing;

        healthPassingLabel.setText(String.valueOf(passing));
        healthFailingLabel.setText(String.valueOf(failing));
        healthEmptyLabel.setVisible(gradeCount == 0);
        healthEmptyLabel.setManaged(gradeCount == 0);

        if (gradeCount == 0) {
            passRateLabel.setText("—");
            passRateCaption.setText("No grades recorded yet");
            passRateBar.setProgress(0);
            healthAverageLabel.setText("—");
            healthSummaryLabel.setText("Pass rate appears once grades are recorded.");
            return;
        }

        int rate = (int) Math.round(passing * 100.0 / gradeCount);
        passRateLabel.setText(rate + "%");
        passRateCaption.setText(passing + " of " + gradeCount + (gradeCount == 1 ? " grade" : " grades")
                + " at or above 10 / 20");
        passRateBar.setProgress((double) passing / gradeCount);

        double average = sum.divide(BigDecimal.valueOf(gradeCount), 2, RoundingMode.HALF_UP).doubleValue();
        healthAverageLabel.setText(String.format(Locale.ROOT, "%.2f / 20", average));
        healthSummaryLabel.setText(passing + " of " + gradeCount + (gradeCount == 1 ? " grade is" : " grades are")
                + " at or above 10 / 20 (" + rate + "%).");
    }

    private void updateLevels(int totalStudents) {
        for (String level : StudentService.LEVELS) {
            int count = 0;
            for (Student student : context.getStudentService().getStudents()) {
                if (level.equals(student.getClassLevel())) {
                    count++;
                }
            }
            double share = totalStudents == 0 ? 0 : (double) count / totalStudents;
            levelBars.get(level).setProgress(share);
            String countText = count == 0 || totalStudents == 0
                    ? String.valueOf(count)
                    : count + "  (" + Math.round(share * 100) + "%)";
            levelCountLabels.get(level).setText(countText);
        }
    }
}
