package vn.edu.vju.lms.common.web;

public record ApiError(int status, String message, String code) {

    public ApiError(int status, String message) {
        this(status, message, null);
    }
}
