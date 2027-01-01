package vn.edu.ptit.courseproject.support.stubs;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.*;
import org.springframework.core.type.AnnotatedTypeMetadata;

import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;

@Configuration(proxyBeanMethods=false)
@Profile("dev")
@Conditional(DevStubConfiguration.DevOnly.class)
public class DevStubConfiguration {
    // CPM01 supplies data only. All queries must come from the domain modules.
    @Bean
    SmartInitializingSingleton requireSingleDevProvider(ListableBeanFactory beans) {
        return () -> {
            for (Class<?> type : List.of(ClassQuery.class, LecturerQuery.class, RubricQuery.class, EnrollmentQuery.class, AssignmentQuery.class, BusinessExceptionQuery.class, ProjectQuery.class, GroupQuery.class, MilestoneQuery.class)) {
                String[] names=beans.getBeanNamesForType(type);
                if (names.length!=1) {
                    throw new IllegalStateException("Expected one dev provider for "+type.getSimpleName()
                            +", found "+Arrays.toString(names));
                }
            }
        };
    }

    static final class DevOnly implements Condition {
        @Override
        public boolean matches(ConditionContext context,AnnotatedTypeMetadata metadata) {
            return Arrays.equals(context.getEnvironment().getActiveProfiles(),new String[]{"dev"})
                    && DevStubConfiguration.class.getResource("/seed-dev.mode")!=null
                    && DevStubConfiguration.class.getResource("/seed-docker.mode")==null;
        }
    }
}
