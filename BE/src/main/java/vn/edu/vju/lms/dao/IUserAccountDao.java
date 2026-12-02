package vn.edu.vju.lms.dao;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.Role;

public interface IUserAccountDao extends IGenericDao<String, UserAccount> {

    List<UserAccount> findByRole(Role value);

    List<UserAccount> findByIds(Collection<String> values);

    /** Login accepts the account code in any letter case (gv001 = GV001). */
    Optional<UserAccount> findByLogin(String code);
}
