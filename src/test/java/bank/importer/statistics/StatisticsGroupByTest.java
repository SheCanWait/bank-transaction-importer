package bank.importer.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class StatisticsGroupByTest {

    @Test
    void parsesSupportedGroupingValuesCaseInsensitively() {
        assertThat(StatisticsGroupBy.from("category")).isEqualTo(StatisticsGroupBy.CATEGORY);
        assertThat(StatisticsGroupBy.from("IBAN")).isEqualTo(StatisticsGroupBy.IBAN);
        assertThat(StatisticsGroupBy.from("month")).isEqualTo(StatisticsGroupBy.MONTH);
    }

    @Test
    void rejectsUnsupportedGroupingValues() {
        assertThatThrownBy(() -> StatisticsGroupBy.from("merchant"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("category, iban, month");
    }
}
