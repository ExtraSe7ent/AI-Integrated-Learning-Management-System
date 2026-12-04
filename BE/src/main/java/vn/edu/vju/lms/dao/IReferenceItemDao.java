package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.ReferenceItem;

public interface IReferenceItemDao extends IGenericDao<String, ReferenceItem> {

    List<ReferenceItem> findByLesson(String value);

    List<ReferenceItem> findByVideoStatus(String value);
}
