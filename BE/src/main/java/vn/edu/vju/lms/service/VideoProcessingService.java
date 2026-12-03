package vn.edu.vju.lms.service;

import jakarta.annotation.PreDestroy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.vju.lms.config.LmsProperties;
import vn.edu.vju.lms.dao.IReferenceItemDao;
import vn.edu.vju.lms.entity.ReferenceItem;

/**
 * "Đang xử lý" → "Đã sẵn sàng" or "Lỗi xử lý" for uploaded videos (mục 3.11 bước 7). Each upload is checked on a
 * background thread after it is saved: the container must be MP4/MOV or WebM and its duration is read. Videos left
 * in PROCESSING by a restart are checked again when the application starts.
 */
@Service
public class VideoProcessingService {

    public static final String READY = "READY";
    public static final String PROCESSING = "PROCESSING";
    public static final String FAILED = "FAILED";
    public static final String UNREADABLE = "Không đọc được định dạng video";

    private static final Logger log = LoggerFactory.getLogger(VideoProcessingService.class);

    private final IReferenceItemDao referenceDao;
    private final FileStorageService storage;
    private final TransactionTemplate transactions;
    private final boolean async;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "video-processing");
        thread.setDaemon(true);
        return thread;
    });

    public VideoProcessingService(IReferenceItemDao referenceDao, FileStorageService storage,
            PlatformTransactionManager transactionManager, LmsProperties properties) {
        this.referenceDao = referenceDao;
        this.storage = storage;
        // A new transaction: after the upload commits, its resources are still bound to the request thread.
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.async = properties.getVideo().isAsyncProcessing();
    }

    /** Checks the video once the current transaction has committed the upload. */
    public void schedule(String referenceId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    submit(referenceId);
                }
            });
        } else {
            submit(referenceId);
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    public void resumeUnfinished() {
        transactions.executeWithoutResult(s -> referenceDao.findByVideoStatus(PROCESSING).forEach(r -> submit(r.getId())));
    }

    private void submit(String referenceId) {
        if (async) {
            worker.submit(() -> process(referenceId));
        } else {
            process(referenceId);
        }
    }

    void process(String referenceId) {
        try {
            transactions.executeWithoutResult(s -> referenceDao.findById(referenceId).ifPresent(this::inspect));
        } catch (RuntimeException e) {
            log.error("Video {} could not be processed", referenceId, e);
        }
    }

    private void inspect(ReferenceItem ref) {
        if (!PROCESSING.equals(ref.getVideoStatus()) || ref.getFilePath() == null) {
            return;
        }
        try {
            Integer duration = VideoInspector.durationSeconds(storage.resolve(ref.getFilePath()));
            ref.setDurationSeconds(duration);
            ref.setVideoStatus(READY);
            ref.setStatusMessage(null);
            log.info("Video {} ready ({} s)", ref.getId(), duration);
        } catch (VideoInspector.UnreadableVideoException e) {
            ref.setVideoStatus(FAILED);
            ref.setStatusMessage(UNREADABLE);
            log.info("Video {} rejected: {}", ref.getId(), e.getMessage());
        }
    }

    @PreDestroy
    void stop() {
        worker.shutdownNow();
    }
}
