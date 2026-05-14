package commands;

import java.io.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UpdateTable implements BaseCommand{
    public void execute(String command) {
        // Ex: update tableName set colName=val where colName<operator>val;
        try{
            String tableName = getTableName(command);

            File tableFile = new File("data/tableData/" + tableName + ".tbl");
            if (!tableFile.exists()) {
                throw new Exception("Table " + tableName + " does not exist.");
            }

            //get set condition - colName,val
            List<String> setValues = getValues(command);

            // load the table's column metadata to validate and process the values
            List<Column> columns = loadColumnsFromMetadata(tableName);

            // validate the column name and value using the column's metadata
            validateValues(columns, setValues);

            //get where condition - colName<operator>val
            String[] parts = command.split("\\s+", 5);
            String condition = parts.length > 4 ? parts[4].trim() : null;

            String whereColumnName=null, operator=null, value=null;
            String[] whereParts = null;
            //check where condition and get the columnName, operator and value
            if (condition != null && condition.toUpperCase().startsWith("WHERE")) {
                condition = condition.substring(5).trim(); // Remove "WHERE"
                whereParts = parseWhereCondition(condition);
                whereColumnName = whereParts[0];
                operator = whereParts[1];
                value = whereParts[2];

                System.out.println("Column: " + whereColumnName + ", Operator: " + operator + ", Value: " + value);
            }

            // update the records in the table
            updateRecords(tableName, columns, setValues, whereParts);

            System.out.println("Update command ran successfully.");
        }
        catch (Exception e){
            System.out.println("Error during UPDATE operation: " + e);
        }
    }

    private String getTableName(String command) throws Exception {
        String[] parts = command.split("\\s+");
        if (parts.length < 3 || !parts[0].equalsIgnoreCase("UPDATE") || !parts[2].equalsIgnoreCase("SET")) {
            throw new Exception("Invalid UPDATE command syntax.");
        }
        return parts[1];
    }

    private List<String> getValues(String command) throws Exception {
        String[] tokens = command.split("\\s+set\\s+", 2); // Split at " SET " with spaces
        if (tokens.length < 2) {
            throw new Exception("Invalid command format. Missing 'SET' clause.");
        }
        String updatePart = tokens[1].split("\\s+where\\s+", 2)[0].trim(); // Get everything before " WHERE "
        String[] parts = updatePart.split("=", 2);
        if (parts.length != 2) {
            throw new Exception("Invalid format in SET clause. Expected 'column_name=value'");
        }
        String columnName = parts[0].trim();
        String newValue = parts[1].trim();

        if (columnName.isEmpty() || newValue.isEmpty()) {
            throw new Exception("Invalid 'SET' clause. Column name or value cannot be empty.");
        }

        return Arrays.asList(columnName, newValue);
    }

    private String[] parseWhereCondition(String condition) throws Exception {
        // Regular expression to match "columnName operator value"
        String regex = "(\\w+)\\s*(<=|>=|<>|=|<|>)\\s*(.+)";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(condition);

        if (matcher.matches()) {
            String columnName = matcher.group(1).trim(); // Extract column name
            String operator = matcher.group(2).trim();  // Extract operator
            String value = matcher.group(3).trim();     // Extract value
            // Remove semicolon if present
            if (value.endsWith(";")) {
                value = value.substring(0, value.length() - 1).trim();
            }
            return new String[] { columnName, operator, value };
        } else {
            throw new Exception("Invalid WHERE clause format. Expected 'columnName operator value'.");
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

    private void validateValues(List<Column> columns, List<String> values) throws Exception {
        String columnName = values.get(0);
        String newColumnValue = values.get(1);

        // Find the column matching the columnName from schema
        Column matchingColumn = null;
        for (Column column : columns) {
            if (column.name.equalsIgnoreCase(columnName)) {
                matchingColumn = column;
                break;
            }
        }

        if (matchingColumn == null) {
            throw new Exception("No column found with name " + columnName);
        }

        // Check for NOT NULL constraint
        if (matchingColumn.isNotNull && (newColumnValue.equalsIgnoreCase("NULL") || newColumnValue.isEmpty())) {
            throw new Exception("Column " + matchingColumn.name + " cannot be NULL.");
        }

        // Validate based on the data type
        switch (matchingColumn.type.toLowerCase()) {
            case "int":
                try {
                    int intValue = Integer.parseInt(newColumnValue);
                    // Example range check for integers
                    if (intValue < Integer.MIN_VALUE || intValue > Integer.MAX_VALUE) {
                        throw new Exception("Value for column " + matchingColumn.name + " is out of range.");
                    }
                } catch (NumberFormatException e) {
                    throw new Exception("Column " + matchingColumn.name + " expects an integer value.");
                }
                break;

            case "float":
                try {
                    float floatValue = Float.parseFloat(newColumnValue);
                    // Example range check for floats
                    if (floatValue < -Float.MAX_VALUE || floatValue > Float.MAX_VALUE) {
                        throw new Exception("Value for column " + matchingColumn.name + " is out of range.");
                    }
                } catch (NumberFormatException e) {
                    throw new Exception("Column " + matchingColumn.name + " expects a float value.");
                }
                break;

            case "boolean":
                if (!newColumnValue.equalsIgnoreCase("true") && !newColumnValue.equalsIgnoreCase("false")) {
                    throw new Exception("Column " + matchingColumn.name + " expects a boolean value ('true' or 'false').");
                }
                break;

            case "text":
                if (!newColumnValue.startsWith("\"") || !newColumnValue.endsWith("\"")) {
                    throw new Exception("Column " + matchingColumn.name + " expects a text value enclosed in double quotes.");
                }
                // Remove quotes to check length
                String textValue = newColumnValue.substring(1, newColumnValue.length() - 1);
                if (textValue.length() > 255) { // Example length limit for text
                    throw new Exception("Text value for column " + matchingColumn.name + " exceeds the maximum length of 255 characters.");
                }
                break;

            case "date":
                try {
                    // Example date format check (YYYY-MM-DD)
                    if (!newColumnValue.matches("\\d{4}-\\d{2}-\\d{2}")) {
                        throw new Exception("Column " + matchingColumn.name + " expects a date value in the format YYYY-MM-DD.");
                    }
                    String[] parts = newColumnValue.split("-");
                    int year = Integer.parseInt(parts[0]);
                    int month = Integer.parseInt(parts[1]);
                    int day = Integer.parseInt(parts[2]);

                    if (month < 1 || month > 12 || day < 1 || day > 31) {
                        throw new Exception("Invalid date value for column " + matchingColumn.name + ".");
                    }
                } catch (Exception e) {
                    throw new Exception("Column " + matchingColumn.name + " expects a valid date value.");
                }
                break;

            default:
                throw new Exception("Unsupported data type " + matchingColumn.type + " for column " + matchingColumn.name + ".");
        }
    }

    // this is a class to represent a column in a table with metadata
    private static class Column {
        String name;
        String type;
        boolean isNotNull;

        Column(String name, String type, boolean isNotNull) {
            this.name = name;
            this.type = type;
            this.isNotNull = isNotNull;
        }

        public String getName() {
            return name;
        }

        public String getType() {
            return type;
        }

        public boolean isNotNull() {
            return isNotNull;
        }
    }

    private void updateRecords(String tableName, List<Column> columns, List<String> setValues, String[] whereValues) throws IOException {
        File tableFile = new File("data/tableData/" + tableName + ".tbl");
        try (RandomAccessFile raf = new RandomAccessFile(tableFile, "rw")) {
            byte[] page = new byte[512];
            raf.read(page);

            int numCells = (page[0x02] << 8) | (page[0x03] & 0xFF);
            int numOfColumnsInSchema = columns.size();
            int numOfRecordsUpdated = 0;
            int setColPosition = -1;
            int whereColPosition = -1;

            // Find the column position for the SET clause
            for (int i = 0; i < numOfColumnsInSchema; i++) {
                if (columns.get(i).getName().equals(setValues.get(0))) {
                    setColPosition = i + 1;         // because of rowid
                    break;
                }
            }

            // check for WHERE clause
            if (whereValues == null || whereValues.length == 0) {
                System.out.println("No WHERE clause provided. Updating all records.");
            }
            else {
                for (int i = 0; i < numOfColumnsInSchema; i++) {
                    if (columns.get(i).getName().equals(whereValues[0])) {
                        whereColPosition = i + 1;    //because of rowid
                        break;
                    }
                }
            }

            for (int i = 0; i < numCells; i++) {
                int cellOffset = ((page[16 + i * 2] & 0xFF) << 8) | (page[17 + i * 2] & 0xFF);
                raf.seek(cellOffset);

                // Read the record data
                String record = new String(page, cellOffset, page.length - cellOffset).trim();
//                String[] recordParts = record.split("\\|", numOfColumnsInSchema+1);

                // Split the record into parts based on schema columns
                String[] recordParts = record.split("\\|");

                // Check and enforce the number of parts to match the schema
                if (recordParts.length > numOfColumnsInSchema+1) {
                    recordParts = Arrays.copyOf(recordParts, numOfColumnsInSchema+1);
                }

                // Remove the trailing '|' from each element if it exists
                for (int z = 0; z < recordParts.length; z++) {
                    recordParts[z] = recordParts[z].replace("|", "");
                }

                boolean conditionMet = true;
                if (whereValues != null && whereValues.length > 0) {
                    conditionMet = false;
                    switch (whereValues[1]) {
                        case "=":
                            conditionMet = recordParts[whereColPosition].equals(whereValues[2]);
                            break;
                        case "<>":
                            conditionMet = !recordParts[whereColPosition].equals(whereValues[2]);
                            break;
                        case ">":
                            conditionMet = Integer.parseInt(recordParts[whereColPosition]) > Integer.parseInt(whereValues[2]);
                            break;
                        case ">=":
                            conditionMet = Integer.parseInt(recordParts[whereColPosition]) >= Integer.parseInt(whereValues[2]);
                            break;
                        case "<":
                            conditionMet = Integer.parseInt(recordParts[whereColPosition]) < Integer.parseInt(whereValues[2]);
                            break;
                        case "<=":
                            conditionMet = Integer.parseInt(recordParts[whereColPosition]) <= Integer.parseInt(whereValues[2]);
                            break;
                        default:
                            throw new Exception("Unsupported operator: " + whereValues[1]);
                    }
                }

                if (conditionMet) {
                    recordParts[setColPosition] = setValues.get(1);
                    int startOfCellContent = (page[0x04] << 8) | (page[0x05] & 0xFF);
                    int startOfEachCellContent = 0;
                    //new record
                    String updatedRecord = String.join("|", recordParts) + "|"; // Append '|' to the record
                    //resize now
                    byte[] recordBytes = updatedRecord.getBytes();
                    int newRecordSize = recordBytes.length;

                    resizeAndShiftRecords(raf, page, i, recordBytes);
                    numOfRecordsUpdated++;
                }
            }
            System.out.println(numOfRecordsUpdated + " records updated.");
        }
        catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }


    private void resizeAndShiftRecords(RandomAccessFile raf, byte[] page, int cellIndex, byte[] newRecord) throws IOException {
        int numCells = (page[0x02] << 8) | (page[0x03] & 0xFF);
        int cellOffset = ((page[16 + cellIndex * 2] & 0xFF) << 8) | (page[17 + cellIndex * 2] & 0xFF);

        int existingRecordSize = (cellIndex == 0) ?
                512 - cellOffset :
                (((page[16 + (cellIndex - 1) * 2] & 0xFF) << 8) | (page[17 + (cellIndex - 1) * 2] & 0xFF)) - cellOffset;
        int sizeDiff = newRecord.length - existingRecordSize;

        int startOfCellContent = ((page[0x04] & 0xFF) << 8) | (page[0x05] & 0xFF);
        if (startOfCellContent - sizeDiff < 16 + (numCells + 1) * 2) {
            throw new IOException("Not enough space to insert the updated record.");
        }

        for (int i = numCells - 1; i > cellIndex; i--) {
            int currentOffset = ((page[16 + i * 2] & 0xFF) << 8) | (page[17 + i * 2] & 0xFF);
            int previousOffset = ((page[16 + (i - 1) * 2] & 0xFF) << 8) | (page[17 + (i - 1) * 2] & 0xFF);
            int recordSize = previousOffset - currentOffset;

            System.arraycopy(page, currentOffset, page, currentOffset - sizeDiff, recordSize);

            int newOffset = currentOffset - sizeDiff;
            page[16 + i * 2] = (byte) ((newOffset >> 8) & 0xFF);
            page[17 + i * 2] = (byte) (newOffset & 0xFF);
        }

        int newOffset = cellOffset - sizeDiff;
        System.arraycopy(newRecord, 0, page, newOffset, newRecord.length);
        page[16 + cellIndex * 2] = (byte) ((newOffset >> 8) & 0xFF);
        page[17 + cellIndex * 2] = (byte) (newOffset & 0xFF);

        startOfCellContent -= sizeDiff;
        page[0x04] = (byte) ((startOfCellContent >> 8) & 0xFF);
        page[0x05] = (byte) (startOfCellContent & 0xFF);

        raf.seek(0);
        raf.write(page);
    }

}
