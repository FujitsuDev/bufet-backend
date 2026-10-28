package ru.fujitsu.cafeteria.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidStaffUserException extends RuntimeException {

    public InvalidStaffUserException(String message) {
        super(message);
    }

}
