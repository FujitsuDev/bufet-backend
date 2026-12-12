package ru.fujitsu.cafeteria.exception;

public class DuplicateKeycloakUserException extends KeycloakClientException {
    public DuplicateKeycloakUserException(String username) {
        super("Username or email is already in use for %s".formatted(username));
    }
}
