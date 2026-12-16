package fr.ensta.tp5.school.app;

import java.util.Objects;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

public class ThemePreferenceStore {

    private static final String DARK_MODE_KEY = "darkMode";
    private final Preferences preferences;

    public ThemePreferenceStore() {
        this(Preferences.userNodeForPackage(ThemePreferenceStore.class));
    }

    ThemePreferenceStore(Preferences preferences) {
        this.preferences = Objects.requireNonNull(preferences, "preferences");
    }

    public boolean isDark() {
        return preferences.getBoolean(DARK_MODE_KEY, false);
    }

    public void setDark(boolean dark) {
        preferences.putBoolean(DARK_MODE_KEY, dark);
        try {
            preferences.flush();
        } catch (BackingStoreException ex) {
            throw new IllegalStateException("Could not save theme preference.", ex);
        }
    }
}
