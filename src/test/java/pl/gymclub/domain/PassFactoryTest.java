package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PassFactoryTest {
    private static final LocalDate START = LocalDate.of(2026, 3, 10);
    private static final MemberId MEMBER_ID = MemberId.generate();
    private final PassFactory factory = new PassFactory();

    @Test
    @DisplayName("Karnet miesięczny jest karnetem czasowym ważnym przez miesiąc")
    void monthlyPassIsTimePassValidForOneMonth() {
        Pass pass = factory.create(PassType.MONTHLY, MEMBER_ID, START);

        assertThat(pass).isInstanceOf(TimePass.class);
        assertThat(pass.validity()).isEqualTo(new ValidityPeriod(START, LocalDate.of(2026, 4, 9)));
    }

    @Test
    @DisplayName("Pakiet 10 wejść ma dziesięć wejść i jest ważny przez trzy miesiące")
    void tenEntriesPassIsEntryPackWithTenEntriesValidForThreeMonths() {
        Pass pass = factory.create(PassType.TEN_ENTRIES, MEMBER_ID, START);

        assertThat(pass)
                .isInstanceOfSatisfying(
                        EntryPackPass.class,
                        entryPack -> assertThat(entryPack.remainingEntries()).isEqualTo(10));
        assertThat(pass.validity()).isEqualTo(new ValidityPeriod(START, LocalDate.of(2026, 6, 9)));
    }

    @ParameterizedTest
    @EnumSource(PassType.class)
    @DisplayName("Utworzony karnet należy do wskazanego członka")
    void createdPassBelongsToGivenMember(PassType type) {
        Pass pass = factory.create(type, MEMBER_ID, START);

        assertThat(pass.memberId()).isEqualTo(MEMBER_ID);
    }

    @Test
    @DisplayName("Każdy utworzony karnet ma inny identyfikator")
    void eachCreatedPassHasDifferentId() {
        Pass first = factory.create(PassType.MONTHLY, MEMBER_ID, START);
        Pass second = factory.create(PassType.MONTHLY, MEMBER_ID, START);

        assertThat(first.id()).isNotEqualTo(second.id());
    }

    @Test
    @DisplayName("Brak rodzaju karnetu, członka lub daty rozpoczęcia zwraca błąd")
    void missingArgumentsAreRejected() {
        assertThatThrownBy(() -> factory.create(null, MEMBER_ID, START))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> factory.create(PassType.MONTHLY, null, START))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> factory.create(PassType.MONTHLY, MEMBER_ID, null))
                .isInstanceOf(NullPointerException.class);
    }
}
