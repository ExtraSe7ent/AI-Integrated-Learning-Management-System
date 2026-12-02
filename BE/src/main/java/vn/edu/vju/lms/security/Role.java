package vn.edu.vju.lms.security;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Arrays;

/** The API speaks the frontend's role codes; Spring Security sees the ROLE_* authority. */
public enum Role {
    STUDENT("sinh-vien", "Sinh viên"),
    LECTURER("giang-vien", "Giảng viên"),
    COURSE_LEADER("truong-nhom-hp", "Trưởng nhóm HP"),
    DEAN("truong-khoa", "Trưởng khoa"),
    ADMIN("admin", "Admin");

    private final String code;
    private final String label;

    Role(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @JsonValue
    public String code() {
        return code;
    }

    public String label() {
        return label;
    }

    public String authority() {
        return "ROLE_" + name();
    }

    @JsonCreator
    public static Role fromCode(String code) {
        return Arrays.stream(values())
                .filter(role -> role.code.equals(code) || role.name().equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Vai trò không hợp lệ: " + code));
    }
}
