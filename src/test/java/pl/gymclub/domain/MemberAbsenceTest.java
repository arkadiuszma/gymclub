package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MemberAbsenceTest {

    private static LocalDate march(int day) {
        return LocalDate.of(2026, 3, day);
    }

    private static Member memberWithAbsences(LocalDate... dates) {
        Member member = new Member(MemberId.generate(), "Jan Kowalski", false);
        for (LocalDate date : dates) {
            member.recordAbsence(date);
        }
        return member;
    }

    @Test
    @DisplayName("Nowy członek nie ma nieobecności ani blokady")
    void newMemberHasNoAbsencesAndNoBlock() {
        Member member = memberWithAbsences();

        assertThat(member.absences()).isEmpty();
        assertThat(member.blockedUntil()).isEmpty();
        assertThat(member.isBlockedOn(march(10))).isFalse();
    }

    @Test
    @DisplayName("Dwie nieobecności w miesiącu nie blokują zapisów")
    void twoAbsencesInMonthDoNotBlock() {
        Member member = memberWithAbsences(march(2), march(3));

        assertThat(member.absences()).containsExactly(march(2), march(3));
        assertThat(member.isBlockedOn(march(3))).isFalse();
    }

    @Test
    @DisplayName("Trzecia nieobecność w miesiącu blokuje zapisy na 7 dni")
    void thirdAbsenceInMonthBlocksForSevenDays() {
        Member member = memberWithAbsences(march(2), march(3), march(20));

        assertThat(member.isBlockedOn(march(20))).isTrue();
        assertThat(member.isBlockedOn(march(26))).isTrue();
        assertThat(member.isBlockedOn(march(27))).isFalse();
        assertThat(member.blockedUntil()).contains(march(27));
    }

    @Test
    @DisplayName("Nieobecności z różnych miesięcy nie sumują się")
    void absencesFromDifferentMonthsAreNotSummed() {
        Member member =
                memberWithAbsences(LocalDate.of(2026, 2, 27), LocalDate.of(2026, 2, 28), march(1));

        assertThat(member.blockedUntil()).isEmpty();
    }

    @Test
    @DisplayName("Kolejna nieobecność w tym samym miesiącu przedłuża blokadę")
    void fourthAbsenceInMonthExtendsBlock() {
        Member member = memberWithAbsences(march(2), march(3), march(20), march(25));

        assertThat(member.blockedUntil()).contains(LocalDate.of(2026, 4, 1));
    }

    @Test
    @DisplayName("Wcześniejsza nieobecność wpisana później nie skraca istniejącej blokady")
    void olderAbsenceDoesNotShortenExistingBlock() {
        Member member = memberWithAbsences(march(2), march(3), march(20), march(10));

        assertThat(member.blockedUntil()).contains(march(27));
    }

    @Test
    @DisplayName("Brak wypełnienia daty nieobecności zwraca błąd")
    void nullAbsenceDateIsRejected() {
        Member member = memberWithAbsences();

        assertThatThrownBy(() -> member.recordAbsence(null))
                .isInstanceOf(NullPointerException.class);
    }
}
