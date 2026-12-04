package vn.edu.vju.lms.rest.impl;

import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.common.web.PageResponse;
import vn.edu.vju.lms.rest.AccountRest;
import vn.edu.vju.lms.security.Role;
import vn.edu.vju.lms.service.AccountService;
import vn.edu.vju.lms.wrapper.AccountWrappers.DeleteRequest;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportCheck;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportRequest;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportResult;
import vn.edu.vju.lms.wrapper.AccountWrappers.ResetPasswordResponse;
import vn.edu.vju.lms.wrapper.AccountWrappers.RoleRequest;
import vn.edu.vju.lms.wrapper.AuthWrappers.AccountWrapper;

@RestController
public class AccountRestImpl implements AccountRest {

    private final AccountService service;

    public AccountRestImpl(AccountService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<PageResponse<AccountWrapper>> search(String q, String role, Boolean active, int page, int size) {
        return ResponseEntity.ok(service.search(q, StringUtils.hasText(role) ? Role.fromCode(role) : null, active, page, size));
    }

    @Override
    public ResponseEntity<AccountWrapper> get(String id) {
        return ResponseEntity.ok(service.get(id));
    }

    @Override
    public ResponseEntity<AccountWrapper> changeRole(String id, RoleRequest request) {
        return ResponseEntity.ok(service.changeRole(id, request.role()));
    }

    @Override
    public ResponseEntity<ResetPasswordResponse> resetPassword(String id) {
        return ResponseEntity.ok(service.resetPassword(id));
    }

    @Override
    public ResponseEntity<AccountWrapper> deactivate(String id) {
        return ResponseEntity.ok(service.setActive(id, false));
    }

    @Override
    public ResponseEntity<AccountWrapper> activate(String id) {
        return ResponseEntity.ok(service.setActive(id, true));
    }

    @Override
    public ResponseEntity<Void> delete(String id, DeleteRequest request) {
        service.delete(id, request.confirmCode());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<ImportCheck> checkImport(ImportRequest request) {
        return ResponseEntity.ok(service.checkImport(request));
    }

    @Override
    public ResponseEntity<ImportResult> importAccounts(ImportRequest request) {
        return ResponseEntity.ok(service.importAccounts(request));
    }
}
