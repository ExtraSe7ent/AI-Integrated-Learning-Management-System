package vn.edu.vju.lms.dao;

import java.util.Collection;
import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.VideoChapter;

public interface IVideoChapterDao extends IGenericDao<String, VideoChapter> {

    List<VideoChapter> findByReference(String referenceId);

    List<VideoChapter> findByReferences(Collection<String> referenceIds);

    void deleteByReference(String referenceId);
}
