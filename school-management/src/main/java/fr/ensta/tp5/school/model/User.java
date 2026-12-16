package fr.ensta.tp5.school.model;

/** Immutable session record for the signed-in administrator. */
public record User(String username, String displayName, String role) {
}
