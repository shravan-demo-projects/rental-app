package com.rental.globalexception;

public class AboutUsNotFoundException extends RuntimeException {
 public AboutUsNotFoundException(String message) {
     super(message);
 }
}