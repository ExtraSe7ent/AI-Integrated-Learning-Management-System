package vn.edu.vju.lms.service;

import java.util.List;
import vn.edu.vju.lms.wrapper.AssistWrappers.DueReminder;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReminderEntry;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReminderScan;

/** Nhắc hạn học tập (Admin, Figma 06 · 08 – 09). */
public interface ReminderService {

    /** Students with self-study or an assignment closing within 24 hours that they have not submitted. */
    List<DueReminder> due();

    /** Records one in-app and one e-mail reminder per student and deadline; repeated scans skip what was recorded. */
    ReminderScan send();

    List<ReminderEntry> log();
}
