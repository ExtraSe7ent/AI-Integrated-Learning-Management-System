package vn.edu.vju.lms.service;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Path;
import java.util.Set;

/**
 * Checks that an uploaded file really is an MP4 / MOV (ISO base media) or WebM (Matroska) video and reads its
 * duration from the container, without any external tool. A file that cannot be read this way is "Lỗi xử lý".
 */
public final class VideoInspector {

    /** The file is not a video the browser can be given. */
    public static class UnreadableVideoException extends Exception {
        public UnreadableVideoException(String message) {
            super(message);
        }
    }

    private static final Set<String> ISO_TOP_BOXES = Set.of("ftyp", "moov", "mdat", "wide", "free", "skip", "pnot");

    private VideoInspector() {
    }

    /** Duration in whole seconds, or null when the container does not state it. */
    public static Integer durationSeconds(Path path) throws UnreadableVideoException {
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "r")) {
            if (file.length() < 16) {
                throw new UnreadableVideoException("Tệp quá nhỏ");
            }
            byte[] head = new byte[8];
            file.readFully(head);
            if ((head[0] & 0xFF) == 0x1A && (head[1] & 0xFF) == 0x45 && (head[2] & 0xFF) == 0xDF && (head[3] & 0xFF) == 0xA3) {
                return round(new Matroska(file).duration());
            }
            String type = new String(head, 4, 4, java.nio.charset.StandardCharsets.ISO_8859_1);
            if (ISO_TOP_BOXES.contains(type)) {
                return round(isoDuration(file));
            }
            throw new UnreadableVideoException("Không phải MP4, MOV hoặc WebM");
        } catch (IOException e) {
            throw new UnreadableVideoException(e.getMessage());
        }
    }

    private static Integer round(Double seconds) {
        return seconds == null || seconds <= 0 || seconds.isNaN() || seconds.isInfinite() ? null : (int) Math.round(seconds);
    }

    // ------------------------------------------------------------------ MP4 / MOV

    private static Double isoDuration(RandomAccessFile file) throws IOException, UnreadableVideoException {
        long end = file.length();
        long pos = 0;
        boolean moov = false;
        while (pos + 8 <= end) {
            file.seek(pos);
            long size = Integer.toUnsignedLong(file.readInt());
            String type = fourcc(file);
            long header = 8;
            if (size == 1) {
                size = file.readLong();
                header = 16;
            } else if (size == 0) {
                size = end - pos;
            }
            if (size < header || pos + size > end && !"mdat".equals(type)) {
                throw new UnreadableVideoException("Hộp " + type + " hỏng");
            }
            if ("moov".equals(type)) {
                moov = true;
                Double duration = mvhd(file, pos + header, pos + size);
                if (duration != null) {
                    return duration;
                }
            }
            pos += size;
        }
        if (!moov) {
            throw new UnreadableVideoException("Thiếu phần mô tả video (moov)");
        }
        return null;
    }

    private static Double mvhd(RandomAccessFile file, long start, long end) throws IOException {
        long pos = start;
        while (pos + 8 <= end) {
            file.seek(pos);
            long size = Integer.toUnsignedLong(file.readInt());
            String type = fourcc(file);
            if (size < 8) {
                return null;
            }
            if ("mvhd".equals(type)) {
                int version = file.readUnsignedByte();
                file.skipBytes(3);
                long timescale;
                long duration;
                if (version == 1) {
                    file.skipBytes(16);
                    timescale = Integer.toUnsignedLong(file.readInt());
                    duration = file.readLong();
                } else {
                    file.skipBytes(8);
                    timescale = Integer.toUnsignedLong(file.readInt());
                    duration = Integer.toUnsignedLong(file.readInt());
                }
                return timescale == 0 ? null : duration / (double) timescale;
            }
            pos += size;
        }
        return null;
    }

    private static String fourcc(RandomAccessFile file) throws IOException {
        byte[] b = new byte[4];
        file.readFully(b);
        return new String(b, java.nio.charset.StandardCharsets.ISO_8859_1);
    }

    // ------------------------------------------------------------------ WebM

    /** Minimal EBML reader: Segment › Info (TimecodeScale, Duration), else the last block time of the clusters. */
    private static final class Matroska {
        private static final long EBML = 0x1A45DFA3L;
        private static final long SEGMENT = 0x18538067L;
        private static final long INFO = 0x1549A966L;
        private static final long TIMECODE_SCALE = 0x2AD7B1L;
        private static final long DURATION = 0x4489L;
        private static final long CLUSTER = 0x1F43B675L;
        private static final long CLUSTER_TIMECODE = 0xE7L;
        private static final long SIMPLE_BLOCK = 0xA3L;
        private static final long BLOCK_GROUP = 0xA0L;
        private static final long BLOCK = 0xA1L;
        private static final long UNKNOWN = -1;

        private final RandomAccessFile file;
        private long scale = 1_000_000;
        private Double duration;
        private long clusterTime;
        private long lastBlock = -1;

        Matroska(RandomAccessFile file) {
            this.file = file;
        }

        Double duration() throws IOException, UnreadableVideoException {
            file.seek(0);
            long id = readId();
            long size = readSize();
            if (id != EBML || size == UNKNOWN) {
                throw new UnreadableVideoException("Thiếu phần đầu EBML");
            }
            file.seek(file.getFilePointer() + size);
            if (readId() != SEGMENT) {
                throw new UnreadableVideoException("Thiếu Segment");
            }
            long segmentSize = readSize();
            long end = segmentSize == UNKNOWN ? file.length() : Math.min(file.length(), file.getFilePointer() + segmentSize);
            walk(end);
            if (duration != null) {
                return duration * scale / 1e9;
            }
            if (lastBlock >= 0) {
                return lastBlock * (double) scale / 1e9;
            }
            throw new UnreadableVideoException("Không có khung hình nào");
        }

        /** Reads Segment children; Cluster, BlockGroup and Info are entered (their size may be unknown). */
        private void walk(long end) throws IOException {
            while (file.getFilePointer() + 2 <= end) {
                long id = readId();
                long size = readSize();
                long start = file.getFilePointer();
                if (id < 0) {
                    return;
                }
                if (id == CLUSTER || id == BLOCK_GROUP || id == INFO) {
                    continue;
                }
                if (size == UNKNOWN || start + size > file.length()) {
                    return;
                }
                if (id == TIMECODE_SCALE) {
                    scale = readUnsigned((int) size);
                } else if (id == DURATION) {
                    duration = size == 4 ? (double) file.readFloat() : size == 8 ? file.readDouble() : null;
                    if (duration != null) {
                        return;
                    }
                } else if (id == CLUSTER_TIMECODE) {
                    clusterTime = readUnsigned((int) size);
                } else if (id == SIMPLE_BLOCK || id == BLOCK) {
                    readSize();
                    short relative = file.readShort();
                    lastBlock = Math.max(lastBlock, clusterTime + relative);
                }
                file.seek(start + size);
            }
        }

        private long readId() throws IOException {
            int first = file.read();
            if (first <= 0) {
                return -1;
            }
            int length = Integer.numberOfLeadingZeros(first) - 23;
            if (length > 4) {
                return -1;
            }
            long value = first;
            for (int i = 1; i < length; i++) {
                value = (value << 8) | file.readUnsignedByte();
            }
            return value;
        }

        private long readSize() throws IOException {
            int first = file.readUnsignedByte();
            if (first == 0) {
                return UNKNOWN;
            }
            int length = Integer.numberOfLeadingZeros(first) - 23;
            long value = first & (0xFF >> length);
            boolean allOnes = value == (0xFF >> length);
            for (int i = 1; i < length; i++) {
                int b = file.readUnsignedByte();
                allOnes &= b == 0xFF;
                value = (value << 8) | b;
            }
            return allOnes ? UNKNOWN : value;
        }

        private long readUnsigned(int size) throws IOException {
            long value = 0;
            for (int i = 0; i < size; i++) {
                value = (value << 8) | file.readUnsignedByte();
            }
            return value;
        }
    }
}
