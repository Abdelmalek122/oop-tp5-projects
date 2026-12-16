package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.model.User;

/** Checks the sign-in form and authenticates the built-in administrator account. */
public class AuthService {

    public static final String DEFAULT_USERNAME = "admin";
    public static final String DEFAULT_PASSWORD = "admin123";
    public static final String DEFAULT_DISPLAY_NAME = "School Administrator";
    public static final String DEFAULT_ROLE = "Administrator";

    /**
     * Validates the input and returns the signed-in user.
     *
     * @throws ValidationException with a message suitable for the login form
     */
    public User login(String username, String password) {
        String user = ValidationRules.clean(username);
        if (user.isEmpty()) {
            throw new ValidationException("Username is required.");
        }
        String pass = ValidationRules.clean(password);
        if (pass.isEmpty()) {
            throw new ValidationException("Password is required.");
        }
        if (!DEFAULT_USERNAME.equals(user) || !DEFAULT_PASSWORD.equals(pass)) {
            throw new ValidationException("Invalid username or password.");
        }
        return new User(DEFAULT_USERNAME, DEFAULT_DISPLAY_NAME, DEFAULT_ROLE);
    }
}
