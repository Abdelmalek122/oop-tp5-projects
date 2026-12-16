package fr.ensta.tp5.school.model;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;

/** A student row; JavaFX properties let tables and forms bind and update live. */
public class Student {

    private final StringProperty id = new SimpleStringProperty(this, "id", "");
    private final StringProperty firstName = new SimpleStringProperty(this, "firstName", "");
    private final StringProperty lastName = new SimpleStringProperty(this, "lastName", "");
    private final ObjectProperty<LocalDate> dateOfBirth = new SimpleObjectProperty<>(this, "dateOfBirth");
    private final StringProperty email = new SimpleStringProperty(this, "email", "");
    private final StringProperty classLevel = new SimpleStringProperty(this, "classLevel", "");

    public Student(String id, String firstName, String lastName, LocalDate dateOfBirth, String email, String classLevel) {
        setId(id);
        setFirstName(firstName);
        setLastName(lastName);
        setDateOfBirth(dateOfBirth);
        setEmail(email);
        setClassLevel(classLevel);
    }

    public String getFullName() {
        return getFirstName() + " " + getLastName();
    }

    public String getId() { return id.get(); }
    public void setId(String value) { id.set(value); }
    public StringProperty idProperty() { return id; }

    public String getFirstName() { return firstName.get(); }
    public void setFirstName(String value) { firstName.set(value); }
    public StringProperty firstNameProperty() { return firstName; }

    public String getLastName() { return lastName.get(); }
    public void setLastName(String value) { lastName.set(value); }
    public StringProperty lastNameProperty() { return lastName; }

    public LocalDate getDateOfBirth() { return dateOfBirth.get(); }
    public void setDateOfBirth(LocalDate value) { dateOfBirth.set(value); }
    public ObjectProperty<LocalDate> dateOfBirthProperty() { return dateOfBirth; }

    public String getEmail() { return email.get(); }
    public void setEmail(String value) { email.set(value); }
    public StringProperty emailProperty() { return email; }

    public String getClassLevel() { return classLevel.get(); }
    public void setClassLevel(String value) { classLevel.set(value); }
    public StringProperty classLevelProperty() { return classLevel; }

    @Override
    public String toString() {
        return getFullName() + " (" + getId() + ")";
    }
}
