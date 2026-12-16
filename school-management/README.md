# ENSTA School Manager

This JavaFX app keeps student, teacher, grade, and attendance records for a school using the Algerian class levels.

## Start the app

You need Java 17 or newer. The first launch needs an internet connection so Maven Wrapper can download Maven and the project dependencies.

- **Windows:** double-click `run.bat`.
- **Command line:** run `mvnw.cmd javafx:run` on Windows, or `./mvnw javafx:run` on macOS/Linux.
- **Tests:** `mvnw.cmd test` (Windows) or `./mvnw test`.

The demo login is `admin` / `admin123`. It is a built-in sample account, not suitable for production use.

## School records

- Student levels are **CP1**, **CP2**, **AI 1–3**, and **SS 1–3**.
- Records are saved as CSV under `data/`. To use another folder, set `-Dschool.data.dir=<folder>` or `SCHOOL_DATA_DIR`.
- Removing a student also removes that student's grades and attendance, after confirmation.

## Features

- Login with inline validation and logout.
- Add, edit, search, and sort student and teacher records.
- Record marks out of 20; averages and pass/fail results are calculated in the app.
- The **Student Overview** page shows one student's marks and attendance, with subject averages, attendance counts, and a date-filtered timeline. New marks use their entry date; old CSV marks without dates remain undated.
- Attendance can be marked Present, Absent, Late, or Excused, with an optional note. Late counts as present in the attendance rate.
- Switch between light and dark themes; the choice is saved for the next launch.
- The dashboard summarizes enrolment, grades, pass rate, and today's attendance.

## Project structure

```text
src/main/java/fr/ensta/tp5/school/
├── app/          application context and service wiring
├── dao/          CSV persistence
├── model/        JavaFX property models and attendance statuses
├── service/      validation, CRUD, summaries, and business rules
├── ui/           FXML controllers and reusable UI helpers
└── SchoolApp.java
src/main/resources/fr/ensta/tp5/school/
├── *.fxml        login, dashboard, student, teacher, grade, attendance, overview views
├── app.css       Campus Daylight theme
└── dark.css      optional dark theme
```

The app uses JavaFX 21, FXML, CSS, and JUnit 5. Student, teacher, grade, and attendance data stay in local CSV files.
