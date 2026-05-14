package commands;

import java.io.*;
import java.util.*;

public class Insert implements BaseCommand {
    @Override
    public void execute(String command) {
        try {
            String tableName = getTableName(command);
            String[] values = getValues(command);

            if (!tableExists(tableName)) {
                throw new Exception("Table " + tableName + " does not exist.");
            }

            List<Column> columns = loadColumnsFromMetadata(tableName);

            if (columns.size() != values.length) {
                throw new Exception("Column count does not match value count. Column count is " + columns.size());
            }

            validateValues(columns, values);

            addRecordToTable(tableName, columns, values);

            System.out.println("Record inserted successfully.");
        } catch (Exception e) {
            System.out.println("Error during INSERT operation: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String getTableName(String command) throws Exception {
        String[] split = command.split("\\s+");
        if (split.length < 4 || !split[0].equalsIgnoreCase("INSERT") || !split[1].equalsIgnoreCase("INTO")) {
            throw new Exception("Invalid INSERT command format.");
        }
        return split[2];
    }

    private String[] getValues(String command) throws Exception {
        int startIndex = command.indexOf('(');
        int endIndex = command.indexOf(')');
        if (startIndex == -1 || endIndex == -1 || endIndex < startIndex) {
            throw new Exception("Invalid value format in INSERT command.");
        }
        String valuesPart = command.substring(startIndex + 1, endIndex);
        String[] values = valuesPart.split(",");
        return valuesPart.split(",");
    }

    private boolean tableExists(String tableName) {
        File tableFile = new File("data/tableData/" + tableName + ".tbl");
        return tableFile.exists();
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

    private void validateValues(List<Column> columns, String[] values) throws Exception {
        for (int i = 0; i < columns.size(); i++) {
            Column column = columns.get(i);
            String value = values[i].trim();

            if (column.isNotNull && (value.equalsIgnoreCase("NULL") || value.isEmpty())) {
                throw new Exception("Column " + column.name + " cannot be NULL.");
            }

            switch (column.type.toLowerCase()) {
                case "int":
                    try {
                        int intValue = Integer.parseInt(value);
                        // Example range check for integers
                        if (intValue < Integer.MIN_VALUE || intValue > Integer.MAX_VALUE) {
                            throw new Exception("Value for column " + column.name + " is out of range.");
                        }
                    } catch (NumberFormatException e) {
                        throw new Exception("Column " + column.name + " expects an integer value.");
                    }
                    break;

                case "float":
                    try {
                        float floatValue = Float.parseFloat(value);
                        // Example range check for floats
                        if (floatValue < -Float.MAX_VALUE || floatValue > Float.MAX_VALUE) {
                            throw new Exception("Value for column " + column.name + " is out of range.");
                        }
                    } catch (NumberFormatException e) {
                        throw new Exception("Column " + column.name + " expects a float value.");
                    }
                    break;

                case "boolean":
                    if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
                        throw new Exception("Column " + column.name + " expects a boolean value ('true' or 'false').");
                    }
                    break;

                case "text":
                    if (!value.startsWith("\"") || !value.endsWith("\"")) {
                        throw new Exception("Column " + column.name + " expects a text value enclosed in double quotes.");
                    }
                    // Remove quotes to check length
                    String textValue = value.substring(1, value.length() - 1);
                    if (textValue.length() > 255) { // Example length limit for text
                        throw new Exception("Text value for column " + column.name + " exceeds the maximum length of 255 characters.");
                    }
                    break;

                case "date":
                    try {
                        // Example date format check (YYYY-MM-DD)
                        if (!value.matches("\\d{4}-\\d{2}-\\d{2}")) {
                            throw new Exception("Column " + column.name + " expects a date value in the format YYYY-MM-DD.");
                        }
                        String[] parts = value.split("-");
                        int year = Integer.parseInt(parts[0]);
                        int month = Integer.parseInt(parts[1]);
                        int day = Integer.parseInt(parts[2]);

                        if (month < 1 || month > 12 || day < 1 || day > 31) {
                            throw new Exception("Invalid date value for column " + column.name + ".");
                        }
                    } catch (Exception e) {
                        throw new Exception("Column " + column.name + " expects a valid date value.");
                    }
                    break;

                default:
                    throw new Exception("Unsupported data type " + column.type + " for column " + column.name + ".");
            }
        }
    }


    private void addRecordToTable(String tableName, List<Column> columns, String[] values) throws IOException {
        File tableFile = new File("data/tableData/" + tableName + ".tbl");
        try (RandomAccessFile raf = new RandomAccessFile(tableFile, "rw")) {
            byte[] page = new byte[512];
            raf.read(page);

            int numCells = (page[0x02] << 8) | (page[0x03] & 0xFF);
            int startOfCellContent = (page[0x04] << 8) | (page[0x05] & 0xFF);

            String[] newVal = new String[values.length+1];
            newVal[0] = "0";
            for (int i = 1; i < newVal.length; i++) {
                newVal[i] = values[i-1];
            }
            String record = String.join("|", newVal) + "|"; // Append '|' to the record
            byte[] recordBytes = record.getBytes();
            int recordSize = recordBytes.length;

            if (startOfCellContent - recordSize < (16 + (numCells + 1) * 2)) {
                throw new IOException("Not enough space to insert record.");
            }

            startOfCellContent -= recordSize;
            page[0x02] = (byte) ((numCells + 1) >> 8);
            page[0x03] = (byte) (numCells + 1);
            page[0x04] = (byte) ((startOfCellContent >> 8) & 0xFF);
            page[0x05] = (byte) (startOfCellContent & 0xFF);

            System.arraycopy(recordBytes, 0, page, startOfCellContent, recordSize);

            page[16 + numCells * 2] = (byte) ((startOfCellContent >> 8) & 0xFF);
            page[17 + numCells * 2] = (byte) (startOfCellContent & 0xFF);

            raf.seek(0);
            raf.write(page);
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
