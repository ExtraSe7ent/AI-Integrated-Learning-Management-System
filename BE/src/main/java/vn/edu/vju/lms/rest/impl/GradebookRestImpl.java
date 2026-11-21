package vn.edu.vju.lms.rest.impl;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.GradebookRest;
import vn.edu.vju.lms.service.GradebookService;
import vn.edu.vju.lms.wrapper.GradebookWrappers.Gradebook;

@RestController
public class GradebookRestImpl implements GradebookRest {

    private final GradebookService service;

    public GradebookRestImpl(GradebookService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<Gradebook> get(String classId) {
        return ResponseEntity.ok(service.gradebook(classId));
    }
}
