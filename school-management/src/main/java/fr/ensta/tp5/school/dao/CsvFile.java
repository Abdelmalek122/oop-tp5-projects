package fr.ensta.tp5.school.dao;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * RFC-4180 style CSV helpers shared by all DAOs: quoting for commas, quotes and
 * newlines, tolerant parsing, and writes that replace the target via a temp file.
 */
public final class CsvFile {

    private CsvFile() {
    }

    /** Encodes one record; fields are quoted only when they contain a comma, quote or line break. */
    public static String encodeRow(List<String> fields) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                out.append(',');
            }
            String value = fields.get(i) == null ? "" : fields.get(i);
            if (needsQuoting(value)) {
                out.append('"').append(value.replace("\"", "\"\"")).append('"');
            } else {
                out.append(value);
            }
        }
        return out.toString();
    }

    private static boolean needsQuoting(String value) {
        return value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
    }

    /** Encodes all rows separated by '\n', with a trailing newline. */
    public static String format(List<List<String>> rows) {
        StringBuilder out = new StringBuilder();
        for (List<String> row : rows) {
            out.append(encodeRow(row)).append('\n');
        }
        return out.toString();
    }

    /**
     * Parses CSV text (LF or CRLF line endings, quoted newlines, doubled quotes).
     * Blank lines are skipped, a leading UTF-8 BOM is ignored, and an unterminated
     * quote simply runs to the end of the text so one broken tail does not crash loading.
     */
    public static List<List<String>> parse(String content) {
        List<List<String>> rows = new ArrayList<>();
        if (content == null || content.isEmpty()) {
            return rows;
        }
        int start = content.charAt(0) == '\uFEFF' ? 1 : 0;
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean fieldTouched = false;
        boolean rowTouched = false;
        int length = content.length();
        for (int i = start; i < length; i++) {
            char c = content.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < length && content.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"' && !fieldTouched) {
                inQuotes = true;
                fieldTouched = true;
                rowTouched = true;
            } else if (c == ',') {
                row.add(field.toString());
                field.setLength(0);
                fieldTouched = false;
                rowTouched = true;
            } else if (c == '\r' || c == '\n') {
                if (c == '\r' && i + 1 < length && content.charAt(i + 1) == '\n') {
                    i++;
                }
                if (rowTouched || fieldTouched) {
                    row.add(field.toString());
                    rows.add(row);
                }
                row = new ArrayList<>();
                field.setLength(0);
                fieldTouched = false;
                rowTouched = false;
            } else {
                field.append(c);
                fieldTouched = true;
                rowTouched = true;
            }
        }
        if (rowTouched || fieldTouched) {
            row.add(field.toString());
            rows.add(row);
        }
        return rows;
    }

    /** Parses a single line into fields; blank input yields an empty list. */
    public static List<String> decodeRow(String line) {
        if (line == null || line.trim().isEmpty()) {
            return List.of();
        }
        List<List<String>> rows = parse(line);
        return rows.isEmpty() ? List.of() : rows.get(0);
    }

    /** Reads and parses a CSV file; a missing file is treated as empty. */
    public static List<List<String>> read(Path file) {
        try {
            if (!Files.exists(file)) {
                return new ArrayList<>();
            }
            return parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
    }

    /**
     * Reads data rows for a table with the given header: a matching first row is
     * treated as the header, and any row whose column count differs is skipped as corrupt.
     */
    public static List<List<String>> readTable(Path file, List<String> expectedHeader) {
        List<List<String>> rows = read(file);
        List<List<String>> table = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (i == 0 && row.equals(expectedHeader)) {
                continue;
            }
            if (row.size() != expectedHeader.size()) {
                continue;
            }
            table.add(row);
        }
        return table;
    }

    /**
     * Writes the header and rows as UTF-8 CSV. Parent folders are created and the
     * target is replaced atomically when the file system supports it.
     */
    public static void write(Path file, List<String> header, List<List<String>> rows) {
        try {
            Path target = file.toAbsolutePath();
            Path dir = target.getParent();
            if (dir != null) {
                Files.createDirectories(dir);
            }
            StringBuilder out = new StringBuilder();
            out.append(encodeRow(header)).append('\n');
            for (List<String> row : rows) {
                out.append(encodeRow(row)).append('\n');
            }
            Path temp = Files.createTempFile(dir, target.getFileName().toString() + ".", ".tmp");
            try {
                Files.writeString(temp, out.toString(), StandardCharsets.UTF_8);
                try {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                    // best effort cleanup
                }
                throw e;
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save " + file, e);
        }
    }
}
