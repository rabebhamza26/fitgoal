package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.function.Executable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class TestSupport {
    private TestSupport() {}
    static ResponseStatusException status(HttpStatus expected, Executable e) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, e);
        assertEquals(expected, ex.getStatusCode());
        return ex;
    }
}