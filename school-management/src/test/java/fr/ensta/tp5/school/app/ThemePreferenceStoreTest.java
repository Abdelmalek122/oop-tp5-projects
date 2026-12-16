package fr.ensta.tp5.school.app;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemePreferenceStoreTest {

    @Test
    void defaultsToLightAndPersistsDarkPreference() throws Exception {
        Preferences node = Preferences.userRoot().node("ensta-school-tests/" + UUID.randomUUID());
        try {
            ThemePreferenceStore preferences = new ThemePreferenceStore(node);

            assertFalse(preferences.isDark());
            preferences.setDark(true);
            assertTrue(new ThemePreferenceStore(node).isDark());
            preferences.setDark(false);
            assertFalse(new ThemePreferenceStore(node).isDark());
        } finally {
            node.removeNode();
        }
    }
}
