package fr.ensta.tp5.school.service;

/** Thrown when user input breaks a business rule; the message is safe to show in an alert. */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
