package fr.ensta.tp5.school.ui;

import fr.ensta.tp5.school.app.AppContext;
import fr.ensta.tp5.school.model.User;
import fr.ensta.tp5.school.service.AuthService;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;


public class MainController {

    private enum View { DASHBOARD, STUDENTS, TEACHERS, GRADES, ATTENDANCE, STUDENT_OVERVIEW }

    private static final DateTimeFormatter HEADER_DATE =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH);

    private final AppContext context;

    @FXML private BorderPane mainRoot;
    @FXML private ToggleGroup navGroup;
    @FXML private ToggleButton navDashboard;
    @FXML private ToggleButton navStudents;
    @FXML private ToggleButton navTeachers;
    @FXML private ToggleButton navGrades;
    @FXML private ToggleButton navAttendance;
    @FXML private ToggleButton navStudentOverview;
    @FXML private ToggleButton themeToggle;
    @FXML private Button logoutButton;
    @FXML private Label pageTitle;
    @FXML private Label pageSubtitle;
    @FXML private Label dateLabel;
    @FXML private Label userInitialsLabel;
    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;
    @FXML private StackPane contentArea;
    @FXML private Node dashboard;
    @FXML private Node students;
    @FXML private Node teachers;
    @FXML private Node grades;
    @FXML private Node attendance;
    @FXML private Node studentOverview;
    @FXML private DashboardController dashboardController;
    @FXML private StudentsController studentsController;
    @FXML private TeachersController teachersController;
    @FXML private GradesController gradesController;
    @FXML private AttendanceController attendanceController;
    @FXML private StudentOverviewController studentOverviewController;

    public MainController(AppContext context) {
        this.context = context;
    }

    @FXML
    private void initialize() {
        User user = context.getCurrentUser();
        if (user == null) {
            user = new User(AuthService.DEFAULT_USERNAME, AuthService.DEFAULT_DISPLAY_NAME, AuthService.DEFAULT_ROLE);
        }
        userNameLabel.setText(user.displayName());
        userRoleLabel.setText(user.role());
        userInitialsLabel.setText(initials(user.displayName()));
        dateLabel.setText(HEADER_DATE.format(LocalDate.now()));
        themeToggle.setSelected(context.getThemePreferenceStore().isDark());
        updateThemeLabel();

        studentsController.setOnStudentDeleted(studentId -> {
            gradesController.deleteGradesForStudent(studentId);
            attendanceController.deleteAttendanceForStudent(studentId);
        });

        showPage(View.DASHBOARD);
    }

    @FXML
    private void handleShowDashboard() {
        showPage(View.DASHBOARD);
    }

    @FXML
    private void handleShowStudents() {
        showPage(View.STUDENTS);
    }

    @FXML
    private void handleShowTeachers() {
        showPage(View.TEACHERS);
    }

    @FXML
    private void handleShowGrades() {
        showPage(View.GRADES);
    }

    @FXML
    private void handleShowAttendance() {
        showPage(View.ATTENDANCE);
    }

    @FXML
    private void handleShowStudentOverview() {
        showPage(View.STUDENT_OVERVIEW);
    }

    @FXML
    private void handleThemeToggle() {
        boolean dark = themeToggle.isSelected();
        context.getThemePreferenceStore().setDark(dark);
        ThemeManager.apply(mainRoot.getScene(), dark);
        updateThemeLabel();
    }

    private void updateThemeLabel() {
        themeToggle.setText(themeToggle.isSelected() ? "Dark mode on" : "Dark mode");
    }

    @FXML
    private void handleLogout() {
        context.showLogin();
    }

    private void showPage(View view) {
        toggle(dashboard, view == View.DASHBOARD);
        toggle(students, view == View.STUDENTS);
        toggle(teachers, view == View.TEACHERS);
        toggle(grades, view == View.GRADES);
        toggle(attendance, view == View.ATTENDANCE);
        toggle(studentOverview, view == View.STUDENT_OVERVIEW);

        switch (view) {
            case DASHBOARD -> {
                navGroup.selectToggle(navDashboard);
                pageTitle.setText("Dashboard");
                pageSubtitle.setText("Your school at a glance — updated live.");
                dashboardController.onShown();
            }
            case STUDENTS -> {
                navGroup.selectToggle(navStudents);
                pageTitle.setText("Students");
                pageSubtitle.setText("Enrol, edit and search student records.");
            }
            case TEACHERS -> {
                navGroup.selectToggle(navTeachers);
                pageTitle.setText("Teachers");
                pageSubtitle.setText("Manage faculty members and their subjects.");
            }
            case GRADES -> {
                navGroup.selectToggle(navGrades);
                pageTitle.setText("Grades");
                pageSubtitle.setText("Record marks out of 20 and follow averages.");
                gradesController.onShown();
            }
            case ATTENDANCE -> {
                navGroup.selectToggle(navAttendance);
                pageTitle.setText("Attendance");
                pageSubtitle.setText("Record and review daily student attendance.");
                attendanceController.onShown();
            }
            case STUDENT_OVERVIEW -> {
                navGroup.selectToggle(navStudentOverview);
                pageTitle.setText("Student Overview");
                pageSubtitle.setText("Review one student's marks and attendance history.");
                studentOverviewController.onShown();
            }
        }
    }

    private static void toggle(Node page, boolean visible) {
        page.setVisible(visible);
        page.setManaged(visible);
    }

    private static String initials(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return "?";
        }
        String[] parts = displayName.trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (String part : parts) {
            if (initials.length() == 2) {
                break;
            }
            initials.append(Character.toUpperCase(part.charAt(0)));
        }
        if (initials.length() == 1 && parts[0].length() > 1) {
            initials.append(Character.toUpperCase(parts[0].charAt(1)));
        }
        return initials.toString();
    }
}
