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
import vn.edu.ptit.courseproject.academic.contracts.dto.AccountSummary;
import vn.edu.ptit.courseproject.academic.contracts.query.AccountQuery;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

@NullMarked
@Service
@Conditional(AcademicDatabaseCondition.class)
public class DatabaseAccountQuery implements AccountQuery {
    private final AccountManagementRepository repository;
    private final CurrentUser currentUser;

    public DatabaseAccountQuery(AccountManagementRepository repository, CurrentUser currentUser) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.currentUser = Objects.requireNonNull(currentUser, "currentUser");
    }

    @Override
    @Transactional(readOnly = true)
    public AccountSummary getAccount(Long userId) {
        Objects.requireNonNull(userId, "userId");
        requireAuthenticatedActor();
        return repository.findById(userId)
                .map(ManagedAccount::toSummary)
                .orElseThrow(() -> new ContractException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountSummary> getAccounts(Set<Long> userIds) {
        Objects.requireNonNull(userIds, "userIds");
        requireAuthenticatedActor();
        if (userIds.isEmpty()) {
            return List.of();
        }
        return repository.findAllByIds(userIds).stream()
                .map(ManagedAccount::toSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAccountEnabled(Long userId) {
        Objects.requireNonNull(userId, "userId");
        requireAuthenticatedActor();
        return repository.findById(userId)
                .map(ManagedAccount::enabled)
                .orElse(false);
    }

    private void requireAuthenticatedActor() {
        Long actorId = currentUser.requireUserId();
        boolean active = repository.findById(actorId)
                .map(ManagedAccount::enabled)
                .orElse(false);
        if (!active) {
            throw new ContractException(ErrorCode.ACCESS_DENIED);
        }
    }
}
