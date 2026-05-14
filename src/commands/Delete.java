package commands;

import java.io.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Delete implements BaseCommand {
    @Override
    public void execute(String command) {
        try {
            String tableName = getTableName(command);

            File tableFile = new File("data/tableData/" + tableName + ".tbl");
            if (!tableFile.exists()) {
                throw new Exception("Table " + tableName + " does not exist.");
            }

            // Parse the WHERE condition
            String[] condition = parseWhereCondition(command);

            // Load column metadata
            List<Column> columns = loadColumnsFromMetadata(tableName);

            // Validate WHERE condition column
            int whereColIndex = validateWhereCondition(columns, condition);

            // Delete records based on the condition
            deleteRecords(tableFile, whereColIndex, condition);

            System.out.println("Delete command ran successfully.");
        } catch (Exception e) {
            System.out.println("Error during DELETE operation: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String getTableName(String command) throws Exception {
        String[] parts = command.split("\\s+");
        if (parts.length < 3 || !parts[0].equalsIgnoreCase("DELETE") || !parts[1].equalsIgnoreCase("FROM")) {
            throw new Exception("Invalid DELETE command syntax.");
        }
        return parts[2];
    }

    private String[] parseWhereCondition(String command) throws Exception {
        String regex = "\\bWHERE\\s+(\\w+)\\s*(=|<>|<|<=|>|>=)\\s*([^;\\s]+)\\s*;?\\s*$";
        Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(command.trim());

        if (matcher.find()) {
            return new String[] { matcher.group(1).trim(), matcher.group(2).trim(), matcher.group(3).trim() };
        } else {
            throw new Exception("Invalid or missing WHERE clause in DELETE command.");
        }
    }

    private List<Column> loadColumnsFromMetadata(String tableName) throws IOException {
        List<Column> columns = new ArrayList<>();
        File metadataFile = new File("data/tableData/davisbase_columns.tbl");
        try (RandomAccessFile raf = new RandomAccessFile(metadataFile, "r")) {
            byte[] page = new byte[512];
            raf.read(page);

            int numCells = (page[0x02] << 8) | (page[0x03] & 0xFF);

            for (int i = 0; i < numCells; i++) {
                int cellOffset = ((page[16 + i * 2] & 0xFF) << 8) | (page[17 + i * 2] & 0xFF);
                raf.seek(cellOffset);

                String record = new String(page, cellOffset, page.length - cellOffset).trim();
                String[] recordParts = record.split("\\|");

                if (recordParts.length >= 5 && recordParts[3].equalsIgnoreCase(tableName)) {
                    columns.add(new Column(recordParts[1], recordParts[4], recordParts[6].equals("1")));
                }
            }
        }
        return columns;
    }

    private int validateWhereCondition(List<Column> columns, String[] condition) throws Exception {
        String columnName = condition[0];
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i).name.equalsIgnoreCase(columnName)) {
                return i + 1; // Include rowid adjustment
            }
        }
        throw new Exception("Column " + columnName + " not found in table.");
    }

    private void deleteRecords(File tableFile, int whereColIndex, String[] condition) throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(tableFile, "rw")) {
            byte[] page = new byte[512];
            raf.read(page);

            int numCells = (page[0x02] << 8) | (page[0x03] & 0xFF);
            int recordsDeleted = 0;
            int alreadyDeletedCount = 0;

            for (int i = 0; i < numCells; i++) {
                int cellOffset = ((page[16 + i * 2] & 0xFF) << 8) | (page[17 + i * 2] & 0xFF);
                raf.seek(cellOffset);

                String record = new String(page, cellOffset, page.length - cellOffset).trim();
                String[] recordParts = record.split("\\|");

                // Check if the row is already deleted
                if ("1".equals(recordParts[0])) {
                    alreadyDeletedCount++;
                    continue; // Skip already deleted rows
                }

                // Get the column value for the WHERE condition
                String columnValue = recordParts[whereColIndex];

                // Evaluate the WHERE condition
                if (evaluateCondition(columnValue, condition)) {
                    // Mark the record as deleted
                    recordParts[0] = "1";
                    String updatedRecord = String.join("|", recordParts) + "|";

                    byte[] updatedBytes = updatedRecord.getBytes();
                    System.arraycopy(updatedBytes, 0, page, cellOffset, updatedBytes.length);
                    recordsDeleted++;
                }
            }

            // Write the updated page back to the file
            raf.seek(0);
            raf.write(page);

            // Output messages
            if (recordsDeleted > 0) {
                System.out.println(recordsDeleted + " records deleted.");
            }
            if (alreadyDeletedCount > 0) {
                System.out.println(alreadyDeletedCount + " records were already deleted.");
            }
            if (recordsDeleted == 0 && alreadyDeletedCount == 0) {
                System.out.println("No records matched the condition.");
            }
        }
    }

    private boolean evaluateCondition(String columnValue, String[] condition) {
        String operator = condition[1];
        String value = condition[2];

        switch (operator) {
            case "=":
                return columnValue.equals(value);
            case "<>":
                return !columnValue.equals(value);
            case ">":
                return Integer.parseInt(columnValue) > Integer.parseInt(value);
            case ">=":
                return Integer.parseInt(columnValue) >= Integer.parseInt(value);
            case "<":
                return Integer.parseInt(columnValue) < Integer.parseInt(value);
            case "<=":
                return Integer.parseInt(columnValue) <= Integer.parseInt(value);
            default:
                throw new IllegalArgumentException("Unsupported operator: " + operator);
        }
    }

    private static class Column {
        String name;
        String type;
        boolean isNotNull;

        Column(String name, String type, boolean isNotNull) {
            this.name = name;
            this.type = type;
            this.isNotNull = isNotNull;
        }
    }
}
