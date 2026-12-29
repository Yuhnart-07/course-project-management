package vn.edu.ptit.courseproject.contracts;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import vn.edu.ptit.courseproject.academic.contracts.dto.Rubric;
import vn.edu.ptit.courseproject.config.TimeConfig;
import vn.edu.ptit.courseproject.shared.exception.ContractException;
import vn.edu.ptit.courseproject.shared.exception.ErrorCode;
import vn.edu.ptit.courseproject.shared.pagination.PageRequest;
import vn.edu.ptit.courseproject.shared.pagination.PageResult;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;
import vn.edu.ptit.courseproject.shared.time.ServerTime;
import vn.edu.ptit.courseproject.shared.web.ContractError;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SharedTypesTest {
    @Test
    void usesAnInjectableClockAndVietnameseLocalTime() {
        assertThat(new TimeConfig().clock().getZone()).isEqualTo(ZoneOffset.UTC);
        var time = new ServerTime(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
        assertThat(time.now()).isEqualTo(Instant.EPOCH);
        assertThat(time.display(Instant.parse("2026-12-28T17:00:00Z")).toLocalDate().toString())
                .isEqualTo("2026-12-29");
    }

    @Test
    void requiresAuthenticatedIdentityAndMapsAllContractErrors() {
        CurrentUser guest = Optional::empty;
        CurrentUser authenticated = () -> Optional.of(9L);
        assertThat(authenticated.requireUserId()).isEqualTo(9L);
        assertThat(assertThrows(ContractException.class, guest::requireUserId).code())
                .isEqualTo(ErrorCode.ACCESS_DENIED);
        assertThat(ErrorCode.values()).extracting(Enum::name).containsExactlyInAnyOrder(
                "RESOURCE_NOT_FOUND", "ACCESS_DENIED", "VALIDATION_FAILED", "INVALID_STATE",
                "VERSION_CONFLICT", "DEADLINE_VIOLATION", "CAPACITY_EXCEEDED",
                "DUPLICATE_REQUEST_CONFLICT", "FILE_STORAGE_FAILED");
        for (var code : ErrorCode.values()) {
            var response = ContractError.from(new ContractException(code));
            assertThat(response.code()).isEqualTo(code);
            assertThat(response.message()).isNotBlank();
        }
    }

    @Test
    void rejectsInvalidPaginationAndUnknownSortFields() {
        assertThrows(ContractException.class, () -> new PageRequest(-1, 10, null, false));
        assertThrows(ContractException.class, () -> new PageRequest(0, 0, null, false));
        var page = new PageRequest(0, 20, "studentCode", false);
        page.validateSort(Set.of("studentCode"));
        var error = assertThrows(ContractException.class, () -> page.validateSort(Set.of("fullName")));
        assertThat(error.code()).isEqualTo(ErrorCode.VALIDATION_FAILED);
        assertThrows(IllegalArgumentException.class, () -> new PageResult<>(List.of(1), 0));
    }

    @Test
    void keepsSnapshotsIndependentOfMutableInput() {
        var input = new ArrayList<>(List.of("An"));
        var page = new PageResult<>(input, 2);
        input.clear();
        assertThat(page.items()).containsExactly("An");
        assertThat(page.total()).isEqualTo(2);
        assertThrows(UnsupportedOperationException.class, () -> page.items().clear());
        assertThrows(NullPointerException.class, () -> new Rubric(null, List.of(), null));
    }
}
