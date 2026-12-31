package vn.edu.ptit.courseproject.academic.rubric;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import vn.edu.ptit.courseproject.academic.courseclass.domain.GroupSizeFeasibility;
import vn.edu.ptit.courseproject.academic.rubric.domain.RubricPolicy;

import static org.assertj.core.api.Assertions.assertThat;

class RubricPolicyAndFeasibilityTest {
    @Test
    void at10_1RejectsZeroOrNon100SumWeightsAndAcceptsValidSplit() {
        assertThat(RubricPolicy.validateWeights(
                new BigDecimal("0"), new BigDecimal("50"), new BigDecimal("50")))
                .containsKey("progressWeight");
        assertThat(RubricPolicy.validateWeights(
                new BigDecimal("20"), new BigDecimal("50"), new BigDecimal("25")))
                .containsKey("weights");
        assertThat(RubricPolicy.validateWeights(
                new BigDecimal("20"), new BigDecimal("50"), new BigDecimal("30")))
                .isEmpty();
        assertThat(RubricPolicy.validateWeights(
                new BigDecimal("25.50"), new BigDecimal("44.50"), new BigDecimal("30.00")))
                .isEmpty();
    }

    @Test
    void at18_5ChecksPartitionFeasibilityFor39Vs40With3To3AndFlexible2To3() {
        assertThat(GroupSizeFeasibility.isFeasible(39, 3, 3)).isTrue();
        assertThat(GroupSizeFeasibility.isFeasible(40, 3, 3)).isFalse();
        assertThat(GroupSizeFeasibility.isFeasible(40, 2, 3)).isTrue();
        assertThat(GroupSizeFeasibility.isFeasible(1, 2, 3)).isFalse();
        assertThat(GroupSizeFeasibility.isFeasible(0, 2, 3)).isFalse();
    }
}
