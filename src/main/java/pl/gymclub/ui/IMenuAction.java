package pl.gymclub.ui;

public interface IMenuAction {
    String title();

    void run(ConsoleIO io);
}
