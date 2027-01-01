package vn.edu.ptit.courseproject.contracts;

import java.util.*;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;

class ProviderSelectionTest {
    private static final String CONFIG="vn.edu.ptit.courseproject.support.stubs.DevStubConfiguration";
    static final List<Class<?>> QUERIES=List.of(ClassQuery.class, LecturerQuery.class, RubricQuery.class, EnrollmentQuery.class, AssignmentQuery.class, BusinessExceptionQuery.class, ProjectQuery.class, GroupQuery.class, MilestoneQuery.class);

    static boolean isDevBuild() {
        return ProviderSelectionTest.class.getResource("/seed-dev.mode")!=null;
    }

    static AnnotationConfigApplicationContext devContext(CurrentUser user,String... profiles) {
        var context=new AnnotationConfigApplicationContext();
        var env=new org.springframework.core.env.StandardEnvironment() {
            @Override
            public Map<String,Object> getSystemProperties() {
                var filtered=new LinkedHashMap<>(super.getSystemProperties());
                filtered.remove("spring.profiles.active");
                filtered.remove("spring.profiles.default");
                return filtered;
            }
        };
        env.setActiveProfiles(profiles);
        context.setEnvironment(env);
        context.registerBean(CurrentUser.class,()->user);
        if (isDevBuild()) context.register(stubConfiguration());
        return context;
    }

    private static Class<?> stubConfiguration() {
        try {
            return Class.forName(CONFIG);
        } catch (ClassNotFoundException error) {
            throw new AssertionError("Missing dev stub configuration",error);
        }
    }

    @Test void profileMatrixMatchesBuildMode() {
        if (!isDevBuild()) assertThatThrownBy(()->Class.forName(CONFIG)).isInstanceOf(ClassNotFoundException.class);
        for (String[] profiles : new String[][]{{},{"dev"},{"test"},{"docker"},{"prod"},{"dev","prod"},{"dev","test"},{"dev","docker"},{"dev","other"}}) {
            try (var context=devContext(Optional::empty,profiles)) {
                boolean enabled=isDevBuild() && Arrays.equals(profiles,new String[]{"dev"});
                if (enabled) QUERIES.forEach(type -> context.getBeanFactory().registerSingleton(type.getName(), mock(type)));
                context.refresh();
                for (Class<?> type : QUERIES) {
                    var providers=context.getBeansOfType(type);
                    assertThat(providers).as("%s %s",type,Arrays.toString(profiles)).hasSize(enabled?1:0);
                    if(enabled) assertThat(providers.values().iterator().next().getClass().getName())
                            .doesNotStartWith("vn.edu.ptit.courseproject.support.stubs.");
                }
            }
        }
    }

    @Test void requiredDependencyAndAmbiguousDependencyFailBeforeUse() {
        try (var missing=devContext(Optional::empty,"test")) {
            missing.registerBean(ConsumerProbe.class);
            assertThatThrownBy(missing::refresh).hasStackTraceContaining("MilestoneQuery");
        }
        try (var exact=devContext(Optional::empty,"test")) {
            exact.registerBean(MilestoneQuery.class,()->mock(MilestoneQuery.class));
            exact.registerBean(ConsumerProbe.class);
            exact.refresh();
            assertThat(exact.getBean(ConsumerProbe.class).query()).isSameAs(exact.getBean(MilestoneQuery.class));
        }
        try (var duplicate=devContext(Optional::empty,"test")) {
            duplicate.registerBean("first",MilestoneQuery.class,()->mock(MilestoneQuery.class));
            duplicate.registerBean("second",MilestoneQuery.class,()->mock(MilestoneQuery.class));
            duplicate.registerBean(ConsumerProbe.class);
            assertThatThrownBy(duplicate::refresh).hasStackTraceContaining("MilestoneQuery");
        }
        if (isDevBuild()) try (var primary=devContext(Optional::empty,"dev")) {
            QUERIES.forEach(type -> primary.getBeanFactory().registerSingleton(type.getName(), mock(type)));
            primary.registerBean("real",MilestoneQuery.class,()->mock(MilestoneQuery.class),bd->bd.setPrimary(true));
            assertThatThrownBy(primary::refresh).hasStackTraceContaining("MilestoneQuery");
        }
    }

    record ConsumerProbe(MilestoneQuery query) {}
}
