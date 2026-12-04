package com.ders.exception;

/** Transisi status kejadian tidak diizinkan. */
public class StatusTidakValidException extends DersException {
    public StatusTidakValidException(String message) { super(message); }
}
