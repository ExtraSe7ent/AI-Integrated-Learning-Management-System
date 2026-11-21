package vn.edu.vju.lms.service.impl;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.IAssessmentDao;
import vn.edu.vju.lms.dao.IAssignmentDao;
import vn.edu.vju.lms.dao.IClassInfoDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.Assessment;
import vn.edu.vju.lms.entity.Assignment;
import vn.edu.vju.lms.entity.ClassInfo;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.TeachingScope;
import vn.edu.vju.lms.service.GradebookService;
import vn.edu.vju.lms.wrapper.GradebookWrappers.Column;
import vn.edu.vju.lms.wrapper.GradebookWrappers.Grade;
import vn.edu.vju.lms.wrapper.GradebookWrappers.Gradebook;
import vn.edu.vju.lms.wrapper.GradebookWrappers.Row;

/** Read-only: like the analytics report it shows stored scores and never finalises expired attempts. */
@Service
public class GradebookServiceImpl implements GradebookService {

    private final TeachingScope scope;
    private final IClassInfoDao classDao;
    private final IUserAccountDao userDao;
    private final IAssignmentDao assignmentDao;
    private final IAssessmentDao assessmentDao;

    public GradebookServiceImpl(TeachingScope scope, IClassInfoDao classDao, IUserAccountDao userDao,
            IAssignmentDao assignmentDao, IAssessmentDao assessmentDao) {
        this.scope = scope;
        this.classDao = classDao;
        this.userDao = userDao;
        this.assignmentDao = assignmentDao;
        this.assessmentDao = assessmentDao;
    }

    @Override
    @Transactional(readOnly = true)
    public Gradebook gradebook(String classId) {
        scope.requireReadClass(classId);
        ClassInfo info = classDao.findById(classId).orElseThrow(() -> new ResourceNotFoundException("Lớp không tồn tại."));
        List<Assignment> assignments = assignmentDao.findAll().stream()
                .filter(a -> classId.equals(a.getClassId()) && Boolean.TRUE.equals(a.getPublished()))
                .sorted(Comparator.comparing(Assignment::getId)).toList();
        Map<String, Map<String, Assessment>> records = new HashMap<>();
        for (Assignment assignment : assignments) {
            Map<String, Assessment> byStudent = new HashMap<>();
            assessmentDao.findByAssignment(assignment.getId()).stream().filter(r -> r.getScore() != null)
                    .forEach(r -> byStudent.put(r.getStudentId(), r));
            records.put(assignment.getId(), byStudent);
        }
        List<Row> rows = info.getStudentIds().stream().map(studentId -> {
            UserAccount account = userDao.findById(studentId).orElse(null);
            List<Grade> grades = assignments.stream().map(assignment -> {
                Assessment record = records.get(assignment.getId()).get(studentId);
                return record == null ? new Grade(assignment.getId(), null, null, null)
                        : new Grade(assignment.getId(), record.getScore(), record.getApproved(), record.getSubmitted());
            }).toList();
            return new Row(studentId, account == null ? studentId : account.getName(),
                    account == null ? null : account.getEmail(), grades);
        }).toList();
        return new Gradebook(info.getId(), info.getName(),
                assignments.stream().map(a -> new Column(a.getId(), a.getTitle())).toList(), rows);
    }
}
