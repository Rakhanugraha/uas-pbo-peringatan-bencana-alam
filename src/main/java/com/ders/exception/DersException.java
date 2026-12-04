package com.ders.exception;

/** Exception checked untuk kesalahan aturan bisnis DERS. */
public class DersException extends Exception {
    public DersException(String message) { super(message); }
    public DersException(String message, Throwable cause) { super(message, cause); }
}
