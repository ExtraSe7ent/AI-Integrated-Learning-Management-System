package vn.edu.vju.lms.dao.impl;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IVideoChapterDao;
import vn.edu.vju.lms.entity.VideoChapter;

@Repository
public class VideoChapterDaoImpl extends HibernateGenericDao<String, VideoChapter> implements IVideoChapterDao {

    public VideoChapterDaoImpl() {
        super(VideoChapter.class);
    }

    @Override
    public List<VideoChapter> findByReference(String referenceId) {
        return where("referenceId", referenceId, "e.startSeconds");
    }

    @Override
    public List<VideoChapter> findByReferences(Collection<String> referenceIds) {
        if (referenceIds == null || referenceIds.isEmpty()) return List.of();
        return list("SELECT e FROM VideoChapter e WHERE e.referenceId IN :ids ORDER BY e.startSeconds",
                Map.of("ids", referenceIds));
    }

    @Override
    public void deleteByReference(String referenceId) {
        entityManager.createQuery("DELETE FROM VideoChapter e WHERE e.referenceId = :referenceId")
                .setParameter("referenceId", referenceId).executeUpdate();
    }
}
