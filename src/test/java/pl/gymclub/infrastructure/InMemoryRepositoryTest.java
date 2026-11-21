package pl.gymclub.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pl.gymclub.domain.ClassSession;
import pl.gymclub.domain.ClassSessionId;
import pl.gymclub.domain.ClassTime;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;

class InMemoryRepositoryTest {
    private final InMemoryRepository<Member, MemberId> members = new InMemoryRepository<>();

    private static Member newMember() {
        return new Member(MemberId.generate(), "Jan Kowalski", false);
    }

    @Test
    @DisplayName("Zapisaną encję można odnaleźć po identyfikatorze")
    void savedEntityCanBeFoundById() {
        Member member = newMember();

        members.save(member);

        assertThat(members.findById(member.id())).contains(member);
    }

    @Test
    @DisplayName("Szukanie po nieznanym identyfikatorze zwraca pusty wynik")
    void unknownIdIsNotFound() {
        assertThat(members.findById(MemberId.generate())).isEmpty();
    }

    @Test
    @DisplayName("Zapisanie encji z istniejącym identyfikatorze zastępuje poprzednią wersję")
    void savingEntityWithExistingIdReplacesPreviousVersion() {
        MemberId id = MemberId.generate();
        members.save(new Member(id, "Jan Kowalski", false));
        members.save(new Member(id, "Jan Nowak", true));

        assertThat(members.findAll()).hasSize(1);
        assertThat(members.findById(id)).map(Member::fullName).contains("Jan Nowak");
    }

    @Test
    @DisplayName("Wszystkie encje są zwracane w kolejności zapisu")
    void findAllReturnsEntitiesInOrderOfSaving() {
        List<Member> saved = Stream.generate(InMemoryRepositoryTest::newMember).limit(3).toList();
        saved.forEach(members::save);

        assertThat(members.findAll()).containsExactlyElementsOf(saved);
    }

    @Test
    @DisplayName("Zwrócona lista encji nie pozwala zmienić zawartości repozytorium")
    void returnedListCannotBeModified() {
        members.save(newMember());
        List<Member> all = members.findAll();
        Member intruder = newMember();

        assertThatThrownBy(() -> all.add(intruder))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("Próba zapisu pustej encji zwraca błąd")
    void savingNullIsRejected() {
        assertThatThrownBy(() -> members.save(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("To samo repozytorium działa dla innego rodzaju encji")
    void sameRepositoryClassWorksForAnotherEntityType() {
        InMemoryRepository<ClassSession, ClassSessionId> sessions = new InMemoryRepository<>();
        ClassTime time = new ClassTime(LocalDateTime.of(2026, 3, 10, 18, 0), Duration.ofHours(1));
        ClassSession session = new ClassSession(ClassSessionId.generate(), "Joga", time, 10);

        sessions.save(session);

        assertThat(sessions.findById(session.id())).contains(session);
    }
}
