package vn.edu.ptit.courseproject.academic.courseclass.application;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.NullMarked;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import vn.edu.ptit.courseproject.academic.courseclass.domain.CourseClassRepository;
import vn.edu.ptit.courseproject.shared.time.ServerTime;

/**
 * Tác vụ định kỳ tự mở đăng ký khi lớp ACTIVE đến khung mở (H-06).
 * Tách khỏi {@link ClassLifecycleService} để gọi {@code openRegistrationBySystem} qua Spring proxy {@code @Transactional}.
 */
@NullMarked
@Configuration
@EnableScheduling
@Conditional(AcademicDatabaseCondition.class)
@ConditionalOnProperty(name = "academic.registration-opener.enabled", havingValue = "true", matchIfMissing = true)
public class RegistrationOpeningScheduler {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(RegistrationOpeningScheduler.class);
    private final CourseClassRepository classRepository;
    private final ClassLifecycleService lifecycleService;
    private final ServerTime serverTime;

    public RegistrationOpeningScheduler(
            CourseClassRepository classRepository,
            ClassLifecycleService lifecycleService,
            ServerTime serverTime) {
        this.classRepository = Objects.requireNonNull(classRepository, "classRepository");
        this.lifecycleService = Objects.requireNonNull(lifecycleService, "lifecycleService");
        this.serverTime = Objects.requireNonNull(serverTime, "serverTime");
    }

    @Scheduled(
            initialDelayString = "${academic.registration-opener.initial-delay-ms:60000}",
            fixedDelayString = "${academic.registration-opener.delay-ms:60000}")
    public void openDueRegistrations() {
        Instant now = serverTime.now();
        List<Long> dueClassIds = classRepository.findActiveUnopenedClassesDueForOpening(now);
        for (Long classId : dueClassIds) {
            try {
                lifecycleService.openRegistrationBySystem(classId);
            } catch (RuntimeException ex) {
                String code = ex instanceof vn.edu.ptit.courseproject.shared.exception.ContractException ce
                        ? ce.code().name() : "UNEXPECTED_ERROR";
                LOG.warn("Không thể mở đăng ký classId={} code={}", classId, code);
            }
        }
    }
}
