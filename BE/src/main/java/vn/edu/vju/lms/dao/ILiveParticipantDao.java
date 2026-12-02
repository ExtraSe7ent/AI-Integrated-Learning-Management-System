package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.LiveParticipant;

public interface ILiveParticipantDao extends IGenericDao<String, LiveParticipant> {

    List<LiveParticipant> findBySession(String value);

    List<LiveParticipant> findByStudent(String value);
}
