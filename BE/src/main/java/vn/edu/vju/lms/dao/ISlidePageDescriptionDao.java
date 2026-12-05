package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.SlidePageDescription;

public interface ISlidePageDescriptionDao extends IGenericDao<String, SlidePageDescription> {

    List<SlidePageDescription> findByLesson(String lessonId);

    void deleteByLesson(String lessonId);
}
