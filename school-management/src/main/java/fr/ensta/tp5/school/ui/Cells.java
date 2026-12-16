package fr.ensta.tp5.school.ui;

import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;


final class Cells {

    static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH);

    private Cells() {
    }

    
    static <S> void text(TableColumn<S, String> column, String extraStyleClass) {
        column.setCellFactory(col -> new TableCell<>() {
            {
                getStyleClass().add(extraStyleClass);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item);
            }
        });
    }

    
    static <S> void day(TableColumn<S, LocalDate> column, String placeholder) {
        column.setCellFactory(col -> new TableCell<>() {
            {
                getStyleClass().add("cell-mono");
            }

            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(item == null ? placeholder : DAY_FORMAT.format(item));
                }
            }
        });
    }

    
    static StringConverter<LocalDate> dayConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : DAY_FORMAT.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), DAY_FORMAT);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        };
    }

    
    static String score(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        String two = String.format(Locale.ROOT, "%.2f", value);
        return two.endsWith("0") ? two.substring(0, two.length() - 1) : two;
    }

    
    static String average(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    
    static String shortDate(LocalDate date) {
        return date.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH));
    }
}
