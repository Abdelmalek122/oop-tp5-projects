package fr.ensta.tp5.school.dao;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvFileTest {

    @TempDir
    Path tempDir;

    @Test
    void encodesPlainFieldsWithoutQuotes() {
        assertEquals("S01,Ada,Lovelace", CsvFile.encodeRow(List.of("S01", "Ada", "Lovelace")));
    }

    @Test
    void quotesFieldsWithCommasQuotesAndNewlines() {
        String encoded = CsvFile.encodeRow(List.of("Doe, Jane", "He said \"hi\"", "line1\nline2", "plain"));
        assertEquals("\"Doe, Jane\",\"He said \"\"hi\"\"\",\"line1\nline2\",plain", encoded);
    }

    @Test
    void treatsNullAsEmptyField() {
        assertEquals("a,,c", CsvFile.encodeRow(java.util.Arrays.asList("a", null, "c")));
    }

    @Test
    void roundTripsTrickyFieldsThroughParse() {
        List<List<String>> rows = List.of(
                List.of("id", "name", "note"),
                List.of("S01", "Doe, Jane", "She said \"hello\""),
                List.of("S02", "Élodie O'Connor", "line one\nline two"),
                List.of("S03", "", "trailing space "),
                List.of("S04", "carriage\rreturn", "plain"));

        assertEquals(rows, CsvFile.parse(CsvFile.format(rows)));
    }

    @Test
    void formatUsesUnixNewlinesAndEndsWithNewline() {
        String text = CsvFile.format(List.of(List.of("a", "b"), List.of("c", "d")));
        assertEquals("a,b\nc,d\n", text);
    }

    @Test
    void parseHandlesCrLfLineEndings() {
        assertEquals(List.of(List.of("a", "b"), List.of("c", "d")), CsvFile.parse("a,b\r\nc,d\r\n"));
    }

    @Test
    void parseSkipsBlankLines() {
        assertEquals(List.of(List.of("a"), List.of("b")), CsvFile.parse("\n\na\n\r\n\nb\n"));
    }

    @Test
    void parseKeepsEmptyFields() {
        assertEquals(List.of(List.of("a", "", "c"), List.of("", "")), CsvFile.parse("a,,c\n,\n"));
    }

    @Test
    void parseHandlesEmptyAndNullContent() {
        assertTrue(CsvFile.parse("").isEmpty());
        assertTrue(CsvFile.parse(null).isEmpty());
    }

    @Test
    void parseStripsUtf8Bom() {
        assertEquals(List.of(List.of("id", "name")), CsvFile.parse("\uFEFFid,name\n"));
    }

    @Test
    void parseKeepsQuotedEmptyAndMultilineValues() {
        assertEquals(List.of(List.of("", "x\ny", "z")), CsvFile.parse("\"\",\"x\ny\",z\n"));
    }

    @Test
    void parseHandlesSpacesAndQuotesInsideUnquotedFields() {
        assertEquals(List.of(List.of("a b", "c\"d")), CsvFile.parse("a b,c\"d\n"));
    }

    @Test
    void decodeRowParsesQuotedFields() {
        assertEquals(List.of("a,b", "c\"d", "e"), CsvFile.decodeRow("\"a,b\",\"c\"\"d\",e"));
    }

    @Test
    void decodeRowIsTolerantOfUnterminatedQuoteAndBlankLines() {
        assertEquals(List.of("abc", "def"), CsvFile.decodeRow("abc,\"def"));
        assertTrue(CsvFile.decodeRow("").isEmpty());
        assertTrue(CsvFile.decodeRow("   ").isEmpty());
    }

    @Test
    void readReturnsEmptyForMissingFile() {
        assertTrue(CsvFile.read(tempDir.resolve("nope.csv")).isEmpty());
    }

    @Test
    void readReturnsEmptyForEmptyFile() throws IOException {
        Path file = tempDir.resolve("empty.csv");
        Files.writeString(file, "");
        assertTrue(CsvFile.read(file).isEmpty());
    }

    @Test
    void writeCreatesParentDirectoriesAndRoundTrips() {
        Path file = tempDir.resolve("nested").resolve("deeper").resolve("data.csv");
        List<List<String>> rows = List.of(List.of("S01", "Ada, Lovelace"), List.of("S02", "Line\nBreak"));

        CsvFile.write(file, List.of("id", "name"), rows);

        assertTrue(Files.exists(file));
        List<List<String>> table = CsvFile.readTable(file, List.of("id", "name"));
        assertEquals(rows, table);
    }

    @Test
    void writeReplacesExistingContentAndLeavesNoTempFiles() throws IOException {
        Path file = tempDir.resolve("data.csv");
        CsvFile.write(file, List.of("id"), List.of(List.of("first"), List.of("second")));
        CsvFile.write(file, List.of("id"), List.of(List.of("only")));

        assertEquals(List.of(List.of("only")), CsvFile.readTable(file, List.of("id")));
        try (var entries = Files.list(tempDir)) {
            assertEquals(List.of(file), entries.toList());
        }
    }

    @Test
    void readTableSkipsHeaderAndRowsWithWrongColumnCount() throws IOException {
        Path file = tempDir.resolve("messy.csv");
        Files.writeString(file, "id,name\nS01,Ada\nbroken\nS02,Without,Header\nS03,Grace\n");

        assertEquals(List.of(List.of("S01", "Ada"), List.of("S03", "Grace")),
                CsvFile.readTable(file, List.of("id", "name")));
    }

    @Test
    void readTableAcceptsHeaderlessFile() throws IOException {
        Path file = tempDir.resolve("headerless.csv");
        Files.writeString(file, "S01,Ada\nS02,Grace\n");

        assertEquals(List.of(List.of("S01", "Ada"), List.of("S02", "Grace")),
                CsvFile.readTable(file, List.of("id", "name")));
    }

    @Test
    void readTableSkipsBomAndCrLfPrefixedHeader() throws IOException {
        Path file = tempDir.resolve("bom.csv");
        Files.writeString(file, "\uFEFFid,name\r\nS01,Ada\r\n");

        assertEquals(List.of(List.of("S01", "Ada")), CsvFile.readTable(file, List.of("id", "name")));
    }
}
