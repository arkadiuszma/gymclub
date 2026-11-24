package pl.gymclub.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;
import java.util.stream.IntStream;

public class ConsoleIO {
    private final BufferedReader in;
    private final PrintStream out;

    public ConsoleIO(BufferedReader in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    public void println() {
        out.println();
    }

    public void println(String text) {
        out.println(text);
    }

    public <T> Optional<T> pick(String title, List<T> items, Function<T, String> label) {
        out.println(title);
        IntStream.range(0, items.size())
                .mapToObj(i -> (i + 1) + ". " + label.apply(items.get(i)))
                .forEach(out::println);
        out.println("0. Wróć");
        OptionalInt choice = readNumber(items.size());
        if (choice.isEmpty() || choice.getAsInt() == 0) {
            return Optional.empty();
        }
        return Optional.of(items.get(choice.getAsInt() - 1));
    }

    public OptionalInt readNumber(int max) {
        while (true) {
            out.print("> ");
            out.flush();
            String line = readLine();
            if (line == null) {
                return OptionalInt.empty();
            }
            OptionalInt number = parse(line);
            if (number.isPresent() && number.getAsInt() >= 0 && number.getAsInt() <= max) {
                return number;
            }
            out.printf("Niepoprawny wybór. Wpisz liczbę od 0 do %s.%n", max);
        }
    }

    private static OptionalInt parse(String text) {
        try {
            return OptionalInt.of(Integer.parseInt(text.trim()));
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    private String readLine() {
        try {
            return in.readLine();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
