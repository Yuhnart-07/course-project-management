package vn.edu.ptit.courseproject.support.fixtures;

import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import org.mockito.invocation.InvocationOnMock;

import vn.edu.ptit.courseproject.shared.exception.*;
import vn.edu.ptit.courseproject.support.fakes.academic.AcademicQueries;
import vn.edu.ptit.courseproject.support.fakes.assessment.AssessmentQueries;
import vn.edu.ptit.courseproject.support.fakes.registration.RegistrationQueries;

import static org.mockito.Mockito.mock;

public final class ConsumerFixtures {
    public static final Instant T=Instant.parse("2026-12-29T03:00:00Z");

    private final Map<Class<?>,Object> providers=new HashMap<>();
    private final Supplier<Long> actor;

    public ConsumerFixtures(Supplier<Long> actor) {
        this.actor=actor;
        AcademicQueries.install(this);
        RegistrationQueries.install(this);
        AssessmentQueries.install(this);
    }

    public <Q> Q get(Class<Q> type) {
        return type.cast(Objects.requireNonNull(providers.get(type),type.getName()));
    }

    @FunctionalInterface
    public interface Handler {
        Object answer(String operation,Long id,InvocationOnMock call);
    }

    public <Q> void install(Class<Q> type,Handler handler) {
        providers.put(type,mock(type,call->{
            if (actor.get()==null || Objects.equals(actor.get(),key("sv10"))) throw error(ErrorCode.ACCESS_DENIED);
            return handler.answer(call.getMethod().getName(),call.getArgument(0),call);
        }));
    }

    public void permit(String... alternatives) {
        if (Arrays.stream(alternatives).map(ConsumerFixtures::key).noneMatch(id->id.equals(actor.get())))
            throw error(ErrorCode.ACCESS_DENIED);
    }

    public String identify(Long id,String... alternatives) {
        return Arrays.stream(alternatives).filter(label->key(label).equals(id)).findFirst()
                .orElseThrow(()->error(ErrorCode.RESOURCE_NOT_FOUND));
    }

    public static ContractException error(ErrorCode code) { return new ContractException(code); }

    public static UnsupportedOperationException unsupported(String method) {
        return new UnsupportedOperationException("No fixture for "+method);
    }

    public static Long key(String value) { return -1L-Integer.toUnsignedLong(value.hashCode()); }

    public static Instant days(int days) { return T.plus(Duration.ofDays(days)); }
}
