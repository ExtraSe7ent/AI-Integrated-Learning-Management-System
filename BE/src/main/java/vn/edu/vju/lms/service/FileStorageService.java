package vn.edu.vju.lms.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.config.LmsProperties;

/** Uploaded slides and reference files, kept outside the web root and only served through checked endpoints. */
@Service
public class FileStorageService {

    /** Video formats accepted for upload (mục 3.11 bước 5) and the type they are served with. */
    public static final java.util.Map<String, String> VIDEO_TYPES = java.util.Map.of(
            "mp4", "video/mp4", "m4v", "video/mp4", "mov", "video/quicktime", "webm", "video/webm");

    private final Path root;
    private final long maxBytes;
    private final long maxVideoBytes;
    private final long maxVideoMb;

    public FileStorageService(LmsProperties properties) {
        this.root = Path.of(properties.getStorage().getRoot()).toAbsolutePath().normalize();
        this.maxBytes = properties.getStorage().getMaxMb() * 1024 * 1024;
        this.maxVideoMb = properties.getVideo().getMaxMb();
        this.maxVideoBytes = maxVideoMb * 1024 * 1024;
    }

    public record Stored(String path, String fileName, long size, String mime) {
    }

    public Stored store(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Chưa chọn tệp.");
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessRuleException("Tệp vượt quá dung lượng cho phép (tối đa 50 MB).");
        }
        return write(file, folder, file.getContentType());
    }

    /** An uploaded video: MP4, MOV or WebM up to lms.video.max-mb (500 MB). */
    public Stored storeVideo(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Chưa chọn video.");
        }
        String type = VIDEO_TYPES.get(extension(file.getOriginalFilename()));
        if (type == null) {
            throw new BusinessRuleException("Chỉ nhận video MP4, MOV hoặc WebM.");
        }
        if (file.getSize() > maxVideoBytes) {
            throw new BusinessRuleException("Video vượt quá dung lượng cho phép (tối đa " + maxVideoMb + " MB).");
        }
        return write(file, folder, type);
    }

    /** Absolute path of a stored file, for reading it on the server. */
    public Path resolve(String relative) {
        Path path = root.resolve(relative).normalize();
        if (!path.startsWith(root)) {
            throw new BusinessRuleException("Đường dẫn tệp không hợp lệ.");
        }
        return path;
    }

    private Stored write(MultipartFile file, String folder, String mime) {
        String original = cleanName(file.getOriginalFilename());
        try (InputStream in = file.getInputStream()) {
            return save(in, folder, original, file.getSize(), mime);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Stored save(InputStream in, String folder, String original, long size, String mime) throws IOException {
        Path dir = root.resolve(folder).normalize();
        if (!dir.startsWith(root)) {
            throw new BusinessRuleException("Đường dẫn lưu tệp không hợp lệ.");
        }
        Files.createDirectories(dir);
        String ext = extension(original);
        Path target = dir.resolve(UUID.randomUUID() + (ext.isEmpty() ? "" : "." + ext));
        Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        return new Stored(root.relativize(target).toString().replace('\\', '/'), original, size,
                mime == null ? "application/octet-stream" : mime);
    }

    public Resource load(String relative) {
        if (relative == null) {
            throw new ResourceNotFoundException("Không tìm thấy tệp.");
        }
        Path path = root.resolve(relative).normalize();
        if (!path.startsWith(root) || !Files.exists(path)) {
            throw new ResourceNotFoundException("Không tìm thấy tệp.");
        }
        return new FileSystemResource(path);
    }

    public void delete(String relative) {
        if (relative == null) {
            return;
        }
        try {
            Path path = root.resolve(relative).normalize();
            if (path.startsWith(root)) {
                Files.deleteIfExists(path);
            }
        } catch (IOException ignored) {
            // A leftover file is harmless; the row that pointed to it is gone.
        }
    }

    /** Page count of a PDF, or the number of slides of a PPTX (each slide is ppt/slides/slideN.xml). */
    public int countPages(String relative) {
        Path path = root.resolve(relative).normalize();
        String ext = extension(path.getFileName().toString());
        try {
            if ("pdf".equals(ext)) {
                try (PDDocument document = Loader.loadPDF(path.toFile())) {
                    return document.getNumberOfPages();
                }
            }
            int slides = 0;
            try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(path))) {
                for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
                    if (entry.getName().matches("ppt/slides/slide\\d+\\.xml")) {
                        slides++;
                    }
                }
            }
            return slides;
        } catch (IOException e) {
            throw new BusinessRuleException("Không đọc được tệp slide. Hãy kiểm tra lại tệp PDF hoặc PPTX.");
        }
    }

    /** Text of every page of a PDF slide, used as the source for AI question suggestions. */
    public java.util.List<String> pageTexts(String relative) {
        java.util.List<String> pages = new java.util.ArrayList<>();
        if (relative == null || !relative.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            return pages;
        }
        try (PDDocument document = Loader.loadPDF(root.resolve(relative).normalize().toFile())) {
            PDFTextStripper stripper = new PDFTextStripper();
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                pages.add(stripper.getText(document));
            }
        } catch (IOException e) {
            return pages;
        }
        return pages;
    }

    public static String extension(String name) {
        int dot = name == null ? -1 : name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String cleanName(String name) {
        String base = name == null ? "tep" : Path.of(name.replace('\\', '/')).getFileName().toString();
        return base.isBlank() ? "tep" : base;
    }
}
