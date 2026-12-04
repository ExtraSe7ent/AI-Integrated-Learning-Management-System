package vn.edu.vju.lms.common.jpa;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.edu.vju.lms.entity.GradeItem;

/** JSON columns for small collections that are always read and written together with their row. */
public final class JsonConverters {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonConverters() {
    }

    static <T> String write(T value) {
        try {
            return value == null ? null : MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không ghi được dữ liệu JSON", e);
        }
    }

    static <T> T read(String json, TypeReference<T> type, T empty) {
        if (json == null || json.isBlank()) {
            return empty;
        }
        try {
            return MAPPER.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không đọc được dữ liệu JSON", e);
        }
    }

    @Converter
    public static class StringListConverter implements AttributeConverter<List<String>, String> {
        @Override
        public String convertToDatabaseColumn(List<String> value) {
            return write(value);
        }

        @Override
        public List<String> convertToEntityAttribute(String json) {
            return read(json, new TypeReference<List<String>>() { }, new ArrayList<>());
        }
    }

    @Converter
    public static class NestedStringListConverter implements AttributeConverter<List<List<String>>, String> {
        @Override
        public String convertToDatabaseColumn(List<List<String>> value) {
            return write(value);
        }

        @Override
        public List<List<String>> convertToEntityAttribute(String json) {
            return read(json, new TypeReference<List<List<String>>>() { }, new ArrayList<>());
        }
    }

    @Converter
    public static class AnswerMapConverter implements AttributeConverter<Map<String, List<String>>, String> {
        @Override
        public String convertToDatabaseColumn(Map<String, List<String>> value) {
            return write(value);
        }

        @Override
        public Map<String, List<String>> convertToEntityAttribute(String json) {
            return read(json, new TypeReference<Map<String, List<String>>>() { }, new LinkedHashMap<>());
        }
    }

    @Converter
    public static class GradeMapConverter implements AttributeConverter<Map<String, GradeItem>, String> {
        @Override
        public String convertToDatabaseColumn(Map<String, GradeItem> value) {
            return write(value);
        }

        @Override
        public Map<String, GradeItem> convertToEntityAttribute(String json) {
            return read(json, new TypeReference<Map<String, GradeItem>>() { }, new LinkedHashMap<>());
        }
    }
}
