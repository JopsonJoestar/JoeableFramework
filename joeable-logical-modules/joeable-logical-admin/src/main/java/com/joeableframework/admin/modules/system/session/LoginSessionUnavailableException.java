package com.joeableframework.admin.modules.system.session;

public class LoginSessionUnavailableException extends RuntimeException {

    public LoginSessionUnavailableException(String message) {
        super(message);
    }

    public LoginSessionUnavailableException(Throwable cause) {
        super("Redis login session operation failed", cause);
    }
}
