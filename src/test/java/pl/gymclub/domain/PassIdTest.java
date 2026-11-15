package pl.gymclub.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PassIdTest {

    @Test
    @DisplayName("Brak wypełnienia identyfikatora jest odrzucany")
    void nullValueIsRejected() {
        assertThatThrownBy(() -> new PassId(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Wygenerowane identyfikatory są różne")
    void generatedIdsAreDifferent() {
        PassId first = PassId.generate();
        PassId second = PassId.generate();

        assertThat(first).isNotEqualTo(second);
    }
}
