package fr.ensta.tp5.school.model;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;

/** One grade out of 20; the generated id never changes once created. */
public class Grade {

    /** Score out of 20 at or above which a grade (or average) passes. */
    public static final double PASS_MARK = 10.0;

    private final String id;
    private final ReadOnlyObjectWrapper<LocalDate> recordedOn;
    private final StringProperty studentId = new SimpleStringProperty(this, "studentId", "");
    private final StringProperty subject = new SimpleStringProperty(this, "subject", "");
    private final ObjectProperty<Double> score = new SimpleObjectProperty<>(this, "score", 0.0);

    public Grade(String id, String studentId, String subject, double score) {
        this(id, studentId, subject, score, null);
    }

    public Grade(String id, String studentId, String subject, double score, LocalDate recordedOn) {
        this.id = id;
        this.recordedOn = new ReadOnlyObjectWrapper<>(this, "recordedOn", recordedOn);
        setStudentId(studentId);
        setSubject(subject);
        setScore(score);
    }

    public String getId() { return id; }

    public LocalDate getRecordedOn() { return recordedOn.get(); }
    public ReadOnlyObjectProperty<LocalDate> recordedOnProperty() { return recordedOn.getReadOnlyProperty(); }

    public String getStudentId() { return studentId.get(); }
    public void setStudentId(String value) { studentId.set(value); }
    public StringProperty studentIdProperty() { return studentId; }

    public String getSubject() { return subject.get(); }
    public void setSubject(String value) { subject.set(value); }
    public StringProperty subjectProperty() { return subject; }

    public double getScore() { return score.get(); }
    public void setScore(double value) { score.set(value); }
    public ObjectProperty<Double> scoreProperty() { return score; }

    /** A grade passes when its score is at least 10 out of 20. */
    public boolean passed() {
        return getScore() >= PASS_MARK;
    }

    @Override
    public String toString() {
        return getId() + " " + getSubject() + " " + getScore();
    }
}
