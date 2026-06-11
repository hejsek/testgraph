package com.example.routing.exception;

public class InvalidCountryException extends RuntimeException {

    public InvalidCountryException(String countryCode) {
        super("Unknown country code: " + countryCode);
    }
}
