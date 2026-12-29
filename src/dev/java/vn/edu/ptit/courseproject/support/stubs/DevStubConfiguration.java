package vn.edu.ptit.courseproject.support.stubs;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.*;
import org.springframework.core.type.AnnotatedTypeMetadata;

import vn.edu.ptit.courseproject.academic.contracts.query.ClassQuery;
import vn.edu.ptit.courseproject.support.stubs.academic.ClassQueryStub;
import vn.edu.ptit.courseproject.academic.contracts.query.LecturerQuery;
import vn.edu.ptit.courseproject.support.stubs.academic.LecturerQueryStub;
import vn.edu.ptit.courseproject.academic.contracts.query.RubricQuery;
import vn.edu.ptit.courseproject.support.stubs.academic.RubricQueryStub;
import vn.edu.ptit.courseproject.registration.contracts.query.EnrollmentQuery;
import vn.edu.ptit.courseproject.support.stubs.registration.EnrollmentQueryStub;
import vn.edu.ptit.courseproject.registration.contracts.query.AssignmentQuery;
import vn.edu.ptit.courseproject.support.stubs.registration.AssignmentQueryStub;
import vn.edu.ptit.courseproject.registration.contracts.query.BusinessExceptionQuery;
import vn.edu.ptit.courseproject.support.stubs.registration.BusinessExceptionQueryStub;
import vn.edu.ptit.courseproject.registration.contracts.query.ProjectQuery;
import vn.edu.ptit.courseproject.support.stubs.registration.ProjectQueryStub;
import vn.edu.ptit.courseproject.registration.contracts.query.GroupQuery;
import vn.edu.ptit.courseproject.support.stubs.registration.GroupQueryStub;
import vn.edu.ptit.courseproject.assessment.contracts.query.MilestoneQuery;
import vn.edu.ptit.courseproject.support.stubs.assessment.MilestoneQueryStub;
import vn.edu.ptit.courseproject.shared.security.CurrentUser;

@Configuration(proxyBeanMethods=false)
@Profile("dev")
@Conditional(DevStubConfiguration.DevOnly.class)
public class DevStubConfiguration {
    @Bean
    DevScenarioData devScenarioData(CurrentUser user) {
        return new DevScenarioData(user);
    }

    @Bean
    ClassQuery classQueryStub(DevScenarioData data) {
        return new ClassQueryStub(data);
    }

    @Bean
    LecturerQuery lecturerQueryStub(DevScenarioData data) {
        return new LecturerQueryStub(data);
    }

    @Bean
    RubricQuery rubricQueryStub(DevScenarioData data) {
        return new RubricQueryStub(data);
    }

    @Bean
    EnrollmentQuery enrollmentQueryStub(DevScenarioData data) {
        return new EnrollmentQueryStub(data);
    }

    @Bean
    AssignmentQuery assignmentQueryStub(DevScenarioData data) {
        return new AssignmentQueryStub(data);
    }

    @Bean
    BusinessExceptionQuery businessExceptionQueryStub(DevScenarioData data) {
        return new BusinessExceptionQueryStub(data);
    }

    @Bean
    ProjectQuery projectQueryStub(DevScenarioData data) {
        return new ProjectQueryStub(data);
    }

    @Bean
    GroupQuery groupQueryStub(DevScenarioData data) {
        return new GroupQueryStub(data);
    }

    @Bean
    MilestoneQuery milestoneQueryStub(DevScenarioData data) {
        return new MilestoneQueryStub(data);
    }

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
