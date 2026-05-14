import commands.*;
import java.io.*;

import java.sql.SQLOutput;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws IOException {
        Scanner scanner = new Scanner(System.in);

        File dataDir = new File("data");
        Directory.createDataDirectory(dataDir);

        System.out.println("Welcome to DavisBase!");
        while (true) {
            System.out.print("davisql> ");
            String in = scanner.nextLine().trim();
            if (!in.endsWith(";")) {
                System.out.println("ERROR: Command must end input with a semicolon (;)");
            }
            else {
                in = in.substring(0,in.length()-1);
                if (in.toUpperCase().contains("EXIT")) {
                    System.out.println("Exiting DavisBase. Goodbye!");
                    break;
                }
                BaseCommand command = CommandFactory.getCommand(in);
                if (command != null) {
                    command.execute(in);
                } else {
                    System.out.println("Invalid command. Please try again.");
                }
            }
        }
        scanner.close();
    }
}

