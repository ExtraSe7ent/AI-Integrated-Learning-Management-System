package vn.edu.vju.lms.dao.impl;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.Role;

@Repository
public class UserAccountDaoImpl extends HibernateGenericDao<String, UserAccount> implements IUserAccountDao {

    public UserAccountDaoImpl() {
        super(UserAccount.class);
    }

    @Override
    public List<UserAccount> findByRole(Role value) {
        return where("role", value, "e.name");
    }

    @Override
    public List<UserAccount> findByIds(Collection<String> values) {
        return whereIn("id", values);
    }

    @Override
    public Optional<UserAccount> findByLogin(String code) {
        return single("SELECT e FROM UserAccount e WHERE LOWER(e.id) = :code", Map.of("code", code.trim().toLowerCase()));
    }
}
