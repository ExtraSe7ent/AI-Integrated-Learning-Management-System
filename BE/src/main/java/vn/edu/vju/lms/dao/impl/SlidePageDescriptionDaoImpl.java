package vn.edu.vju.lms.dao.impl;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.ISlidePageDescriptionDao;
import vn.edu.vju.lms.entity.SlidePageDescription;

@Repository
public class SlidePageDescriptionDaoImpl extends HibernateGenericDao<String, SlidePageDescription>
        implements ISlidePageDescriptionDao {

    public SlidePageDescriptionDaoImpl() {
        super(SlidePageDescription.class);
    }

    @Override
    public List<SlidePageDescription> findByLesson(String lessonId) {
        return where("lessonId", lessonId, "e.page");
    }

    @Override
    public void deleteByLesson(String lessonId) {
        entityManager.createQuery("DELETE FROM SlidePageDescription e WHERE e.lessonId = :lessonId")
                .setParameter("lessonId", lessonId).executeUpdate();
    }
}
