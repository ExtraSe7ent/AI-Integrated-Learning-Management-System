package vn.edu.vju.lms.rest.impl;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.vju.lms.rest.ReminderRest;
import vn.edu.vju.lms.service.ReminderService;
import vn.edu.vju.lms.wrapper.AssistWrappers.DueReminder;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReminderEntry;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReminderScan;

@RestController
public class ReminderRestImpl implements ReminderRest {

    private final ReminderService reminders;

    public ReminderRestImpl(ReminderService reminders) {
        this.reminders = reminders;
    }

    @Override
    public ResponseEntity<List<DueReminder>> due() {
        return ResponseEntity.ok(reminders.due());
    }

    @Override
    public ResponseEntity<ReminderScan> send() {
        return ResponseEntity.ok(reminders.send());
    }

    @Override
    public ResponseEntity<List<ReminderEntry>> log() {
        return ResponseEntity.ok(reminders.log());
    }
}
