package pl.gymclub.infrastructure;

import java.io.PrintStream;
import java.time.format.DateTimeFormatter;
import pl.gymclub.application.IDomainEventListener;
import pl.gymclub.domain.IDomainEvent;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.MemberPromotedFromWaitingList;

public class PromotionNotifier implements IDomainEventListener {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private final IRepository<Member, MemberId> members;
    private final PrintStream out;

    public PromotionNotifier(IRepository<Member, MemberId> members, PrintStream out) {
        this.members = members;
        this.out = out;
    }

    @Override
    public void handle(IDomainEvent event) {
        if (event instanceof MemberPromotedFromWaitingList promoted) {
            String memberName =
                    members.findById(promoted.memberId())
                            .map(Member::fullName)
                            .orElse(promoted.memberId().value().toString());
            out.printf(
                    "Powiadomienie dla %s: zwolniło się miejsce na zajęciach %s (%s)%n",
                    memberName, promoted.className(), FORMAT.format(promoted.classStart()));
        }
    }
}
