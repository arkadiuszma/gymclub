package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MemberTest {
    private static final MemberId ID = MemberId.generate();

    @Test
    @DisplayName("Członek zachowuje podane dane")
    void memberKeepsGivenData() {
        Member member = new Member(ID, "Jan Kowalski", true);

        assertThat(member.id()).isEqualTo(ID);
        assertThat(member.fullName()).isEqualTo("Jan Kowalski");
        assertThat(member.isStudent()).isTrue();
    }

    @Test
    @DisplayName("Spacje na początku i końcu imienia i nazwiska są usuwane")
    void fullNameIsStripped() {
        Member member = new Member(ID, "  Jan Kowalski ", false);

        assertThat(member.fullName()).isEqualTo("Jan Kowalski");
    }

    @Test
    @DisplayName("Brak wypełnienia identyfikatora zwraca błąd")
    void nullIdIsRejected() {
        assertThatThrownBy(() -> new Member(null, "Jan Kowalski", false))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Brak podania imienia i nazwiska zwraca błąd")
    void nullFullNameIsRejected() {
        assertThatThrownBy(() -> new Member(ID, null, false))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Brak wypełnienia imienia i nazwiska zwraca błąd")
    void blankFullNameIsRejected() {
        assertThatThrownBy(() -> new Member(ID, "   ", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Członkowie z tym samym identyfikatorem są równi mimo innych danych")
    void membersWithSameIdAreEqualDespiteOtherData() {
        Member first = new Member(ID, "Jan Kowalski", false);
        Member second = new Member(ID, "Anna Nowak", true);

        assertThat(first).isEqualTo(second)
                .hasSameHashCodeAs(second);
    }

    @Test
    @DisplayName("Członkowie z różnymi identyfikatorami nie są równi")
    void membersWithDifferentIdsAreNotEqual() {
        Member first = new Member(MemberId.generate(), "Jan Kowalski", false);
        Member second = new Member(MemberId.generate(), "Jan Kowalski", false);

        assertThat(first).isNotEqualTo(second);
    }
}
