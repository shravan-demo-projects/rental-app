package com.rental.globalexception;

public class AboutUsAlreadyExistsException extends RuntimeException {
 public AboutUsAlreadyExistsException(String message) {
     super(message);
 }
}
