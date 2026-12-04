package vn.edu.vju.lms.service;

import vn.edu.vju.lms.common.web.PageResponse;
import vn.edu.vju.lms.security.Role;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportCheck;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportRequest;
import vn.edu.vju.lms.wrapper.AccountWrappers.ImportResult;
import vn.edu.vju.lms.wrapper.AccountWrappers.ResetPasswordResponse;
import vn.edu.vju.lms.wrapper.AuthWrappers.AccountWrapper;

/** Quản lý tài khoản của Admin (mục 6.1 – 6.6). */
public interface AccountService {

    PageResponse<AccountWrapper> search(String q, Role role, Boolean active, int page, int size);

    AccountWrapper get(String id);

    AccountWrapper changeRole(String id, Role role);

    ResetPasswordResponse resetPassword(String id);

    AccountWrapper setActive(String id, boolean active);

    void delete(String id, String confirmCode);

    ImportCheck checkImport(ImportRequest request);

    ImportResult importAccounts(ImportRequest request);
}
