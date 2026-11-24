package pl.gymclub.ui;

import java.util.List;
import java.util.OptionalInt;
import java.util.stream.IntStream;

public class ConsoleMenu {
    private final ConsoleIO io;
    private final List<IMenuAction> actions;

    public ConsoleMenu(ConsoleIO io, List<IMenuAction> actions) {
        this.io = io;
        this.actions = List.copyOf(actions);
    }

    public void run() {
        io.println("=== GymClub ===");
        boolean running = true;
        while (running) {
            printMenu();
            OptionalInt choice = io.readNumber(actions.size());
            if (choice.isEmpty() || choice.getAsInt() == 0) {
                running = false;
            } else {
                actions.get(choice.getAsInt() - 1).run(io);
            }
        }
        io.println("Do widzenia!");
    }

    private void printMenu() {
        io.println();
        IntStream.range(0, actions.size())
                .mapToObj(i -> (i + 1) + ". " + actions.get(i).title())
                .forEach(io::println);
        io.println("0. Wyjście");
    }
}
