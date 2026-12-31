package uhc.menu;

import uhc.game.CommunityMode;

import java.io.IOException;
import java.util.Scanner;

/**
 * The menu in the console.
 */
public final class Menu {

    /** What the program does for the options in the menu. */
    public interface Actions {

        /** @return the community for which the last datapack was made. */
        CommunityMode getMode();

        /** Reads the data files and makes the datapack. */
        void generate(CommunityMode mode) throws IOException;

        /** Divides the players into teams. */
        void generateTeams(Scanner scanner) throws IOException;
    }

    private final Actions actions;
    private final Scanner scanner = new Scanner(System.in);

    public Menu(Actions actions) {
        this.actions = actions;
    }

    /** Shows the menu until the user chooses to exit. */
    public void run() {
        boolean running = true;
        while (running) {
            show();
            if (!scanner.hasNextLine()) {
                return;
            }
            try {
                running = execute(scanner.nextLine().trim());
            } catch (IOException | RuntimeException e) {
                System.out.println("Something went wrong: " + e.getMessage());
            }
        }
        System.out.println("Exiting System.");
    }

    private void show() {
        System.out.println("-----------------\n");
        System.out.println("Gamemode: " + actions.getMode());
        System.out.println("Options:\n");
        System.out.println("Change Gamemode (c[n])");
        for (CommunityMode mode : CommunityMode.values()) {
            System.out.println("  c" + mode.ordinal() + ": " + mode);
        }
        System.out.println("Re-run (r)");
        System.out.println("Generate teams (t)");
        System.out.println("Exit (exit)");
        System.out.println("-----------------");
        System.out.print("> ");
    }

    /** @return whether the menu has to be shown again. */
    private boolean execute(String input) throws IOException {
        if (input.equals("exit")) {
            return false;
        }
        if (input.equals("r")) {
            actions.generate(actions.getMode());
        } else if (input.equals("t")) {
            actions.generateTeams(scanner);
        } else if (input.matches("c\\d{1,3}")) {
            actions.generate(CommunityMode.fromNumber(Integer.parseInt(input.substring(1))));
        } else {
            System.out.println("Input not recognized.");
        }
        return true;
    }
}
