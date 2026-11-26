package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PassUsageTest {
    private static final LocalDate START = LocalDate.of(2026, 3, 1);
    private static final LocalDate END = LocalDate.of(2026, 3, 31);
    private static final LocalDate DAY = LocalDate.of(2026, 3, 10);
    private static final MemberId MEMBER_ID = MemberId.generate();
    private static final ValidityPeriod MARCH = new ValidityPeriod(START, END);

    private static Pass timePass() {
        return new TimePass(PassId.generate(), MEMBER_ID, MARCH);
    }

    private static Pass entryPack(int entries) {
        return new EntryPackPass(PassId.generate(), MEMBER_ID, MARCH, entries);
    }

    @Test
    @DisplayName("Użycie karnetu czasowego niczego nie zmienia")
    void usingTimePassChangesNothing() {
        Pass pass = timePass();

        pass.registerUsageOn(DAY);

        assertThat(pass.validity()).isEqualTo(MARCH);
        assertThat(pass.isActiveOn(DAY)).isTrue();
    }

    @Test
    @DisplayName("Karnet czasowy nie ma niczego do zwrotu")
    void timePassHasNothingToRefund() {
        Pass pass = timePass();

        pass.registerUsageOn(DAY);

        assertThat(pass.canRefundUsage()).isFalse();
    }

    @Test
    @DisplayName("Użycie karnetu pakietowego zużywa jedno wejście")
    void usingEntryPackConsumesOneEntry() {
        Pass pass = entryPack(10);

        pass.registerUsageOn(DAY);

        assertThat(pass)
                .isInstanceOfSatisfying(
                        EntryPackPass.class,
                        entryPack -> assertThat(entryPack.remainingEntries()).isEqualTo(9));
    }

    @Test
    @DisplayName("Karnet pakietowy ma co zwracać dopiero po użyciu")
    void entryPackCanRefundOnlyAfterUsage() {
        Pass pass = entryPack(10);
        boolean beforeUsage = pass.canRefundUsage();

        pass.registerUsageOn(DAY);

        assertThat(beforeUsage).isFalse();
        assertThat(pass.canRefundUsage()).isTrue();
    }

    @Test
    @DisplayName("Zwrot użycia przywraca wejście do pakietu")
    void refundingUsageRestoresEntry() {
        Pass pass = entryPack(1);
        pass.registerUsageOn(DAY);

        pass.refundUsage();

        assertThat(pass.isActiveOn(DAY)).isTrue();
        assertThat(pass.canRefundUsage()).isFalse();
    }
}
