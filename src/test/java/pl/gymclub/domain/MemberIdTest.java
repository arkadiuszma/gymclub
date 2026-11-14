package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MemberIdTest {

    @Test
    @DisplayName("Brak identyfikatora zwraca błąd")
    void nullValueIsRejected() {
        assertThatThrownBy(() -> new MemberId(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Wygenerowane identyfikatory są różne")
    void generatedIdsAreDifferent() {
        MemberId first = MemberId.generate();
        MemberId second = MemberId.generate();

        assertThat(first).isNotEqualTo(second);
    }
}
