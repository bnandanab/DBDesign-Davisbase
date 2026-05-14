package commands;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class DropIndex implements BaseCommand {

    @Override
    public void execute(String in) {
        String indexFileName = null;
        String tableFileName = null;
        try {
            indexFileName = getIndexName(in);
            tableFileName = getTableName(in);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        String indexFilePath = "data/indexData/";
        
        File indexFile = new File(indexFilePath+indexFileName+".ndx");


        
        if (indexFile.exists()) {
            try {
                if(!checkTableIndex(tableFileName,indexFileName)){
                    System.out.println("The index file you are deleting is not correctly matching to the table file you have provided or there is no tablefile created so you cant drop corresponding index file");
                } else {
                    if (indexFile.delete()) {
                        updateagaintonull(tableFileName,indexFileName);
                        System.out.println("Index file deleted successfully: " + indexFileName);
                    } else {
                        System.out.println("Failed to delete the index file: " + indexFilePath);
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        } else {
            System.out.println("Index file does not does not exist: " + indexFile.getAbsolutePath());
        }
    }
    private String getIndexName(String in) throws Exception {
        String[] split = in.split("\\s+");
        if (split.length < 3 || !(split[0].equalsIgnoreCase("DROP")) || !(split[1].equalsIgnoreCase("INDEX"))) {
            throw new Exception("Invalid indexname. Please try again.");
        }
        return split[2];
    }
    private String getTableName(String in) throws Exception {
        String[] split = in.split("\\s+");
        if (split.length < 5 || !(split[3].equalsIgnoreCase("ON"))) {
            throw new Exception("Invalid table name, Please try again.");
        }
        String tN = split[4];

        // Remove the semicolon if it is present at the end of the table name
        if (tN.endsWith(";")) {
            tN = tN.substring(0, tN.length() - 1); // Remove the last character
        }
        return tN;
    }

    private boolean checkTableIndex(String tablen, String indexn) throws Exception {
        String TABLE_LIST_FILE = "data/tables_list.txt";

            try (BufferedReader reader = new BufferedReader(new FileReader(TABLE_LIST_FILE))) {
                String line;
                while ((line = reader.readLine()) != null) {
                // Split by comma and get only the table name (first part)
                    String[] parts = line.split(",");
                    if(parts[0].endsWith(";")) {
                        parts[0] = parts[0].substring(0, parts[0].length() - 1); // Remove the semicolon from the end
                    }
                   //
                    // System.out.println(parts[0]);
                    if(parts[0].equals(tablen) && parts[1].equals(indexn)){
                        return true;// Add only the table name (ignore the index)
                    }
                }
               // return false;
            } catch (IOException e) {
                System.out.println("Error reading table names: " + e.getMessage());
            }

        return false;
    }
    private void updateagaintonull(String tablen, String indexn) throws Exception {

        String filePath = "data/tables_list.txt";
                try {
                    List<String> lines = new ArrayList<>();
                    try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            lines.add(line);
                        }
                    }

                    List<String> modifiedLines = new ArrayList<>();
                    for (String line : lines) {
                        String[] parts = line.split(","); // Assuming tab-separated values
                        if (parts.length == 2) {
                            if(parts[0].equals(tablen) && parts[1].equals(indexn)){
                                modifiedLines.add(parts[0] + "," + "null");
                            } else {
                                modifiedLines.add(parts[0] + "," + parts[1]);
                            }
                        }
                    }

                    // Write the modified lines back to the file
                    try (BufferedWriter bw = new BufferedWriter(new FileWriter(filePath))) {
                        for (String modifiedLine : modifiedLines) {
                            bw.write(modifiedLine);
                            bw.newLine(); // Add a new line after each modified line
                        }
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
    }
}
