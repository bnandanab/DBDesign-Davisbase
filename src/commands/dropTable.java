package commands;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class dropTable implements BaseCommand {
    @Override
    public void execute(String in) {

        String tableFileName = null;
        try {
            tableFileName = getTableName(in);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        String tableFilePath = "data/tableData/";

        File tableFile = new File(tableFilePath+tableFileName+".tbl");

        if (tableFile.exists()) {
            try {
                if (tableFile.delete()) {
                    updateagaintonull(tableFileName);
                    System.out.println("Table file dropped successfully: " + tableFileName);
                } else {
                    System.out.println("Failed to drop the table file: " + tableFilePath);
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        } else {
            System.out.println("Table file does not does not exist: " + tableFile.getAbsolutePath());
        }
    }

    private String getTableName(String in) throws Exception {
        String[] split = in.split("\\s+");
        if (split.length < 3 || !(split[1].equalsIgnoreCase("TABLE"))) {
            throw new Exception("Invalid table name, Please try again.");
        }
        String tN = split[2];

        // Remove the semicolon if it is present at the end of the table name
        if (tN.endsWith(";")) {
            tN = tN.substring(0, tN.length() - 1); // Remove the last character
        }
        return tN;
    }


    private void updateagaintonull(String tablen) throws Exception {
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
                    if(!parts[0].equals(tablen) ){
                        modifiedLines.add(parts[0] + "," + "null");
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
