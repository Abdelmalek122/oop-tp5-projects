package fr.ensta.tp5.school.service;

import fr.ensta.tp5.school.model.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthServiceTest {

    private final AuthService auth = new AuthService();

    @Test
    void defaultAdminSignsIn() {
        User user = auth.login("admin", "admin123");

        assertEquals(AuthService.DEFAULT_USERNAME, user.username());
        assertEquals(AuthService.DEFAULT_DISPLAY_NAME, user.displayName());
        assertEquals("Administrator", user.role());
        assertEquals("School Administrator", user.displayName());
    }

    @Test
    void trimsUsernameAndPasswordBeforeChecking() {
        User user = auth.login("  admin  ", "  admin123  ");
        assertEquals("admin", user.username());
    }

    @Test
    void rejectsBlankUsername() {
        assertMessage("Username is required.", () -> auth.login("", "admin123"));
        assertMessage("Username is required.", () -> auth.login("   ", "admin123"));
        assertMessage("Username is required.", () -> auth.login(null, "admin123"));
    }

    @Test
    void rejectsBlankPassword() {
        assertMessage("Password is required.", () -> auth.login("admin", ""));
        assertMessage("Password is required.", () -> auth.login("admin", "   "));
        assertMessage("Password is required.", () -> auth.login("admin", null));
    }

    @Test
    void reportsMissingUsernameFirstWhenBothAreBlank() {
        assertMessage("Username is required.", () -> auth.login("", ""));
    }

    @Test
    void rejectsWrongPassword() {
        assertMessage("Invalid username or password.", () -> auth.login("admin", "wrong"));
        assertMessage("Invalid username or password.", () -> auth.login("admin", "admin1234"));
    }

    @Test
    void rejectsWrongUsername() {
        assertMessage("Invalid username or password.", () -> auth.login("root", "admin123"));
        assertMessage("Invalid username or password.", () -> auth.login("Admin", "admin123"));
    }

    private static void assertMessage(String expected, org.junit.jupiter.api.function.Executable action) {
        ValidationException error = assertThrows(ValidationException.class, action);
        assertEquals(expected, error.getMessage());
    }
}
