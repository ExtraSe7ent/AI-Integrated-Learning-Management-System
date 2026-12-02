package vn.edu.vju.lms.rest.impl;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.AuthRest;
import vn.edu.vju.lms.service.AuthService;
import vn.edu.vju.lms.wrapper.AuthWrappers.AccountWrapper;
import vn.edu.vju.lms.wrapper.AuthWrappers.ChangePasswordRequest;
import vn.edu.vju.lms.wrapper.AuthWrappers.LoginRequest;
import vn.edu.vju.lms.wrapper.AuthWrappers.LoginResponse;

@RestController
public class AuthRestImpl implements AuthRest {

    private final AuthService service;

    public AuthRestImpl(AuthService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<LoginResponse> login(LoginRequest request) {
        return ResponseEntity.ok(service.login(request));
    }

    @Override
    public ResponseEntity<AccountWrapper> me() {
        return ResponseEntity.ok(service.me());
    }

    @Override
    public ResponseEntity<AccountWrapper> changePassword(ChangePasswordRequest request) {
        return ResponseEntity.ok(service.changePassword(request));
    }
}
