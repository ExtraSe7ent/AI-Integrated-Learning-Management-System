package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IReferenceItemDao;
import vn.edu.vju.lms.entity.ReferenceItem;

@Repository
public class ReferenceItemDaoImpl extends HibernateGenericDao<String, ReferenceItem> implements IReferenceItemDao {

    public ReferenceItemDaoImpl() {
        super(ReferenceItem.class);
    }

    @Override
    public List<ReferenceItem> findByLesson(String value) {
        return where("lessonId", value, "e.createdAt");
    }

    @Override
    public List<ReferenceItem> findByVideoStatus(String value) {
        return where("videoStatus", value, null);
    }
}
