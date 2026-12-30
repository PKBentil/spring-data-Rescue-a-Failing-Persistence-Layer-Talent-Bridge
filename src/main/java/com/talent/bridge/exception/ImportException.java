package com.talent.bridge.exception;
// Checked on purpose: a bad row is an expected, recoverable condition.
public class ImportException extends Exception {
    public ImportException(String message) { super(message); }
}
