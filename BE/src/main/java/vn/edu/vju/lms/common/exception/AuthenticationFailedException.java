package vn.edu.vju.lms.common.exception;

/** Login refused; the message is the exact sentence the login screen shows, the code tells the cases apart. */
public class AuthenticationFailedException extends RuntimeException {

    private final String code;

    public AuthenticationFailedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
