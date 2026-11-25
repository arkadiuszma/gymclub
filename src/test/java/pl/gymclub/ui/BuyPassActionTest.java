package pl.gymclub.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.domain.EntryPackPass;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassFactory;
import pl.gymclub.domain.PassId;
import pl.gymclub.domain.PassPriceCalculator;
import pl.gymclub.domain.StandardPricing;
import pl.gymclub.domain.StudentPricing;
import pl.gymclub.domain.TimePass;
import pl.gymclub.domain.ValidityPeriod;
import pl.gymclub.infrastructure.InMemoryRepository;

class BuyPassActionTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-03-08T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 8);
    private final InMemoryRepository<Member, MemberId> members = new InMemoryRepository<>();
    private final InMemoryRepository<Pass, PassId> passes = new InMemoryRepository<>();
    private final Member jan = new Member(MemberId.generate(), "Jan Kowalski", false);
    private final Member anna = new Member(MemberId.generate(), "Anna Nowak", true);

    BuyPassActionTest() {
        members.save(jan);
        members.save(anna);
    }

    private String run(String input) {
        StandardPricing standard = new StandardPricing();
        PassPriceCalculator calculator =
                new PassPriceCalculator(standard, new StudentPricing(standard));
        BuyPassAction action =
                new BuyPassAction(new PassFactory(), calculator, members, passes, CLOCK);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        action.run(new ConsoleIO(new BufferedReader(new StringReader(input)), out));
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("Zakup karnetu miesięcznego tworzy karnet czasowy ważny od dziś")
    void buyingMonthlyPassCreatesTimePassValidFromToday() {
        String output = run("1\n1\n");

        Pass pass = passes.findAll().getFirst();
        assertThat(pass).isInstanceOf(TimePass.class);
        assertThat(pass.memberId()).isEqualTo(jan.id());
        assertThat(pass.validity()).isEqualTo(new ValidityPeriod(TODAY, LocalDate.of(2026, 4, 7)));
        assertThat(output)
                .contains("Kupiono: Karnet miesięczny", "ważny do 07.04.2026", "cena 120.00 zł");
    }

    @Test
    @DisplayName("Zakup pakietu 10 wejść tworzy karnet pakietowy z dziesięcioma wejściami")
    void buyingTenEntriesCreatesEntryPackPass() {
        String output = run("1\n2\n");

        Pass pass = passes.findAll().getFirst();
        assertThat(pass)
                .isInstanceOfSatisfying(
                        EntryPackPass.class,
                        entryPack -> assertThat(entryPack.remainingEntries()).isEqualTo(10));
        assertThat(output)
                .contains("Kupiono: Pakiet 10 wejść", "ważny do 07.06.2026", "cena 150.00 zł");
    }

    @Test
    @DisplayName("Student płaci cenę ze zniżką")
    void studentPaysDiscountedPrice() {
        String output = run("2\n1\n");

        assertThat(output)
                .contains("Kupiono: Karnet miesięczny", "ważny do 07.04.2026", "cena 96.00 zł");
        assertThat(passes.findAll().getFirst().memberId()).isEqualTo(anna.id());
    }

    @Test
    @DisplayName("Lista rodzajów karnetów pokazuje ceny dla wybranego członka")
    void typeListShowsPricesForSelectedMember() {
        String output = run("1\n0\n");

        assertThat(output)
                .contains(
                        "Karnet miesięczny (cena: 120.00 zł)", "Pakiet 10 wejść (cena: 150.00 zł)");
        assertThat(passes.findAll()).isEmpty();
    }

    @Test
    @DisplayName("Wybór zera przy wyborze członka wraca bez zakupu")
    void zeroWhenChoosingMemberReturnsWithoutBuying() {
        run("0\n");

        assertThat(passes.findAll()).isEmpty();
    }
}
