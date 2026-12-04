package vn.edu.vju.lms.rest.impl;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.DeanRest;
import vn.edu.vju.lms.service.CourseService;
import vn.edu.vju.lms.service.OverviewService;
import vn.edu.vju.lms.wrapper.CourseWrappers.CodesRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.CountResult;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseDetail;
import vn.edu.vju.lms.wrapper.CourseWrappers.CreateCourseRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.CreateCourseResponse;
import vn.edu.vju.lms.wrapper.CourseWrappers.EnrollCheck;
import vn.edu.vju.lms.wrapper.CourseWrappers.EnrollRequest;
import vn.edu.vju.lms.wrapper.CourseWrappers.PersonOption;
import vn.edu.vju.lms.wrapper.OverviewWrappers.DeanOverview;

@RestController
public class DeanRestImpl implements DeanRest {

    private final CourseService courses;
    private final OverviewService overview;

    public DeanRestImpl(CourseService courses, OverviewService overview) {
        this.courses = courses;
        this.overview = overview;
    }

    @Override
    public ResponseEntity<DeanOverview> overview(String semester) {
        return ResponseEntity.ok(overview.dean(semester));
    }

    @Override
    public ResponseEntity<List<CourseCard>> courses(String semester, String q) {
        return ResponseEntity.ok(courses.deanCourses(semester, q));
    }

    @Override
    public ResponseEntity<List<String>> semesters() {
        return ResponseEntity.ok(courses.semesters());
    }

    @Override
    public ResponseEntity<CreateCourseResponse> create(CreateCourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courses.create(request));
    }

    @Override
    public ResponseEntity<CourseDetail> detail(String courseId) {
        return ResponseEntity.ok(courses.detail(courseId));
    }

    @Override
    public ResponseEntity<List<PersonOption>> lecturers(String q) {
        return ResponseEntity.ok(courses.lecturers(q));
    }

    @Override
    public ResponseEntity<List<PersonOption>> leaders() {
        return ResponseEntity.ok(courses.leaders());
    }

    @Override
    public ResponseEntity<List<PersonOption>> candidates(String courseId, String q) {
        return ResponseEntity.ok(courses.students(courseId, q));
    }

    @Override
    public ResponseEntity<EnrollCheck> check(String courseId, EnrollRequest request) {
        return ResponseEntity.ok(courses.checkStudents(courseId, request));
    }

    @Override
    public ResponseEntity<CountResult> add(String courseId, EnrollRequest request) {
        return ResponseEntity.ok(courses.addStudents(courseId, request));
    }

    @Override
    public ResponseEntity<CountResult> remove(String courseId, CodesRequest request) {
        return ResponseEntity.ok(courses.removeStudents(courseId, request));
    }
}
