package fr.ensta.tp5.school.model;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;
import java.util.Objects;

public class Attendance {

    private final ReadOnlyStringWrapper id;
    private final StringProperty studentId;
    private final ObjectProperty<LocalDate> date;
    private final ObjectProperty<AttendanceStatus> status;
    private final StringProperty note;

    public Attendance(String id, String studentId, LocalDate date, AttendanceStatus status, String note) {
        this.id = new ReadOnlyStringWrapper(this, "id", Objects.requireNonNull(id, "id"));
        this.studentId = new SimpleStringProperty(this, "studentId", Objects.requireNonNull(studentId, "studentId"));
        this.date = new SimpleObjectProperty<>(this, "date", Objects.requireNonNull(date, "date"));
        this.status = new SimpleObjectProperty<>(this, "status", Objects.requireNonNull(status, "status"));
        this.note = new SimpleStringProperty(this, "note", note == null ? "" : note);
    }

    public String getId() { return id.get(); }
    public ReadOnlyStringProperty idProperty() { return id.getReadOnlyProperty(); }
    public String getStudentId() { return studentId.get(); }
    public StringProperty studentIdProperty() { return studentId; }
    public LocalDate getDate() { return date.get(); }
    public ObjectProperty<LocalDate> dateProperty() { return date; }
    public AttendanceStatus getStatus() { return status.get(); }
    public ObjectProperty<AttendanceStatus> statusProperty() { return status; }
    public String getNote() { return note.get(); }
    public StringProperty noteProperty() { return note; }

    public void setDate(LocalDate value) { date.set(Objects.requireNonNull(value, "date")); }
    public void setStatus(AttendanceStatus value) { status.set(Objects.requireNonNull(value, "status")); }
    public void setNote(String value) { note.set(value == null ? "" : value); }
}
