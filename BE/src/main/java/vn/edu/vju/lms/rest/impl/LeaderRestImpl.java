package vn.edu.vju.lms.rest.impl;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.LeaderRest;
import vn.edu.vju.lms.service.OverviewService;
import vn.edu.vju.lms.wrapper.CourseWrappers.CourseCard;
import vn.edu.vju.lms.wrapper.OverviewWrappers.LeaderOverview;

@RestController
public class LeaderRestImpl implements LeaderRest {

    private final OverviewService service;

    public LeaderRestImpl(OverviewService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<LeaderOverview> overview() {
        return ResponseEntity.ok(service.leader());
    }

    @Override
    public ResponseEntity<List<CourseCard>> courses(String q, String status, String semester) {
        return ResponseEntity.ok(service.leaderCourses(q, status, semester));
    }
}
