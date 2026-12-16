package fr.ensta.tp5.school.app;

import fr.ensta.tp5.school.dao.CsvGradeDao;
import fr.ensta.tp5.school.dao.CsvAttendanceDao;
import fr.ensta.tp5.school.dao.CsvStudentDao;
import fr.ensta.tp5.school.dao.CsvTeacherDao;
import fr.ensta.tp5.school.model.User;
import fr.ensta.tp5.school.service.AuthService;
import fr.ensta.tp5.school.service.AttendanceService;
import fr.ensta.tp5.school.service.GradeService;
import fr.ensta.tp5.school.service.StudentService;
import fr.ensta.tp5.school.service.TeacherService;
import fr.ensta.tp5.school.service.StudentOverviewService;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Composition root: owns the services (and their CSV files) and the signed-in
 * session, and forwards navigation requests to the JavaFX application.
 */
public class AppContext {

    /** Implemented by the application shell to swap between the login and main scenes. */
    public interface Navigator {
        void showMain(User user);

        void showLogin();
    }

    public static final String DATA_DIR_PROPERTY = "school.data.dir";
    public static final String DATA_DIR_ENV = "SCHOOL_DATA_DIR";
    public static final String DEFAULT_DATA_DIR = "data";

    private final Path dataDir;
    private final AuthService authService = new AuthService();
    private final StudentService studentService;
    private final TeacherService teacherService;
    private final GradeService gradeService;
    private final AttendanceService attendanceService;
    private final StudentOverviewService studentOverviewService;
    private final ThemePreferenceStore themePreferenceStore = new ThemePreferenceStore();
    private Navigator navigator;
    private User currentUser;

    public AppContext() {
        this(resolveDataDir());
    }

    public AppContext(Path dataDir) {
        this.dataDir = Objects.requireNonNull(dataDir, "dataDir").toAbsolutePath().normalize();
        studentService = new StudentService(new CsvStudentDao(this.dataDir.resolve("students.csv")));
        teacherService = new TeacherService(new CsvTeacherDao(this.dataDir.resolve("teachers.csv")));
        gradeService = new GradeService(new CsvGradeDao(this.dataDir.resolve("grades.csv")), studentService);
        attendanceService = new AttendanceService(new CsvAttendanceDao(this.dataDir.resolve("attendance.csv")), studentService);
        studentOverviewService = new StudentOverviewService(studentService, gradeService, attendanceService);
    }

    /** Data folder from -Dschool.data.dir, then SCHOOL_DATA_DIR, then ./data. */
    public static Path resolveDataDir() {
        String property = System.getProperty(DATA_DIR_PROPERTY);
        if (property != null && !property.isBlank()) {
            return Path.of(property.trim());
        }
        String env = System.getenv(DATA_DIR_ENV);
        if (env != null && !env.isBlank()) {
            return Path.of(env.trim());
        }
        return Path.of(DEFAULT_DATA_DIR);
    }

    public Path getDataDir() { return dataDir; }

    public AuthService getAuthService() { return authService; }

    public StudentService getStudentService() { return studentService; }

    public TeacherService getTeacherService() { return teacherService; }

    public GradeService getGradeService() { return gradeService; }

    public AttendanceService getAttendanceService() { return attendanceService; }

    public StudentOverviewService getStudentOverviewService() { return studentOverviewService; }

    public ThemePreferenceStore getThemePreferenceStore() { return themePreferenceStore; }

    public User getCurrentUser() { return currentUser; }

    public void setNavigator(Navigator navigator) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    public void showMain(User user) {
        currentUser = Objects.requireNonNull(user, "user");
        requireNavigator().showMain(user);
    }

    public void showLogin() {
        currentUser = null;
        requireNavigator().showLogin();
    }

    private Navigator requireNavigator() {
        if (navigator == null) {
            throw new IllegalStateException("No navigator registered");
        }
        return navigator;
    }
}
