package pl.gymclub.ui;

import static java.lang.String.format;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import pl.gymclub.domain.IRepository;
import pl.gymclub.domain.Member;
import pl.gymclub.domain.MemberId;
import pl.gymclub.domain.Money;
import pl.gymclub.domain.Pass;
import pl.gymclub.domain.PassFactory;
import pl.gymclub.domain.PassId;
import pl.gymclub.domain.PassPriceCalculator;
import pl.gymclub.domain.PassType;

public class BuyPassAction implements IMenuAction {
    private final PassFactory passFactory;
    private final PassPriceCalculator priceCalculator;
    private final IRepository<Member, MemberId> members;
    private final IRepository<Pass, PassId> passes;
    private final Clock clock;

    public BuyPassAction(
            PassFactory passFactory,
            PassPriceCalculator priceCalculator,
            IRepository<Member, MemberId> members,
            IRepository<Pass, PassId> passes,
            Clock clock) {
        this.passFactory = passFactory;
        this.priceCalculator = priceCalculator;
        this.members = members;
        this.passes = passes;
        this.clock = clock;
    }

    @Override
    public String title() {
        return "Kup karnet";
    }

    @Override
    public void run(ConsoleIO io) {
        List<Member> memberList = members.findAll();
        if (memberList.isEmpty()) {
            io.println("Brak członków w systemie.");
            return;
        }
        Optional<Member> member = io.pick("Wybierz członka:", memberList, Member::fullName);
        if (member.isEmpty()) {
            return;
        }
        Member buyer = member.get();
        Optional<PassType> type =
                io.pick(
                        "Wybierz rodzaj karnetu:",
                        List.of(PassType.values()),
                        passType -> offer(buyer, passType));
        if (type.isEmpty()) {
            return;
        }
        Money price = priceCalculator.priceFor(buyer, type.get());
        Pass pass = passFactory.create(type.get(), buyer.id(), LocalDate.now(clock));
        passes.save(pass);
        io.println(
                format(
                        "Kupiono: %s, ważny do %s, cena %s.",
                        Labels.passType(type.get()), Labels.date(pass.validity().to()), price));
    }

    private String offer(Member buyer, PassType type) {
        Money price = priceCalculator.priceFor(buyer, type);
        return format("%s (cena: %s)", Labels.passType(type), price);
    }
}
