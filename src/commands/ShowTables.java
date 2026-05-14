package commands;

import java.io.*;
import java.util.*;

public class ShowTables implements BaseCommand {
    private static final String TABLE_LIST_FILE = "data/tables_list.txt";
    @Override
    public void execute(String in) {
        try {
            File tableListFile = new File(TABLE_LIST_FILE);
            if (!tableListFile.exists()) {
                System.out.println("No tables found.");
                return;
            }
            List<String> tables = new ArrayList<>();
            // Read the table names from the file
            try (BufferedReader reader = new BufferedReader(new FileReader(TABLE_LIST_FILE))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split(",");  // Split by comma
                    if (parts.length > 0 && !parts[0].equals("null")) {
                        tables.add(parts[0]);  // Add the table name (first part)
                    }
                }
            }

            // Display the list of tables
            if (tables.isEmpty()) {
                System.out.println("No tables found.");
            } else {
                for (String table : tables) {
                    System.out.println(table);
                }
            }
        } catch (IOException e) {
            System.out.println("Error reading table names: " + e.getMessage());
        }
    }
}
