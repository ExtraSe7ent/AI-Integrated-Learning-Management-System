package vn.edu.vju.lms.service;

import java.util.List;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AppealRequest;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AppealResponseRequest;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AppealView;

/** Phúc khảo: sinh viên gửi (mục 2.7), giảng viên chấm lại và phản hồi (mục 3.9). */
public interface AppealService {

    AppealView create(String attemptId, AppealRequest request);

    AppealView get(String appealId);

    List<AppealView> lecturerAppeals(String status);

    AppealView respond(String appealId, AppealResponseRequest request);

    int pendingCount();
}
