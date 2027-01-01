package vn.edu.ptit.courseproject.academic.account.application;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Conditional;
import vn.edu.ptit.courseproject.academic.audit.infrastructure.persistence.AcademicDatabaseCondition;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ptit.courseproject.academic.account.domain.AccountManagementRepository;
import vn.edu.ptit.courseproject.academic.account.domain.ManagedAccount;
import vn.edu.ptit.courseproject.academic.authentication.application.AcademicActorGuard;
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class DatabaseAccountQuery implements AccountQuery {
    private final AccountManagementRepository repository;
    private final AcademicActorGuard actorGuard;

    public DatabaseAccountQuery(AccountManagementRepository repository, AcademicActorGuard actorGuard) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.actorGuard = Objects.requireNonNull(actorGuard, "actorGuard");
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Map<Long, String> getStudentCodes(Set<Long> userIds) {
        actorGuard.requireActiveActor();
        return repository.findAllByIds(userIds).stream().filter(row -> row.studentCode() != null)
                .collect(java.util.stream.Collectors.toUnmodifiableMap(ManagedAccount::userId, ManagedAccount::studentCode));
    }

    @Override
    @Transactional
    public java.util.Map<String, Long> resolveStudentCodes(Set<String> codes) {
        if (actorGuard.requireActiveActor().userType() != vn.edu.ptit.courseproject.academic.contracts.dto.UserType.ADMIN)
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        return repository.resolveStudentCodes(codes);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountSummary getAccount(Long userId) {
        Objects.requireNonNull(userId, "userId");
        actorGuard.requireActiveActorOrSystem();
        return repository.findById(userId)
                .map(ManagedAccount::toSummary)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountSummary> getAccounts(Set<Long> userIds) {
        Objects.requireNonNull(userIds, "userIds");
        actorGuard.requireActiveActorOrSystem();
        if (userIds.isEmpty()) {
            return List.of();
        }
        for (Long id : userIds) {
            if (id == null) {
                throw new ContractException(ErrorCode.VALIDATION_FAILED);
            }
        }
        return repository.findAllByIds(userIds).stream()
                .map(ManagedAccount::toSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAccountEnabled(Long userId) {
        Objects.requireNonNull(userId, "userId");
        actorGuard.requireActiveActorOrSystem();
        return repository.findById(userId)
                .map(ManagedAccount::enabled)
                .orElse(false);
    }
}
