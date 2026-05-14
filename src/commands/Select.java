package commands;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;
import java.util.Objects;

public class Select implements BaseCommand {
    public void execute(String in) {
        try {
            String[] parts = in.split("(?i)WHERE");
            String baseQuery = parts[0].trim();
            String condition = parts.length > 1 ? parts[1].trim() : null;
            if (in.endsWith(";")) {
                in = in.substring(0, in.length() - 1);  // Remove the last character
            }

            String[] queryParts = baseQuery.split("\\s+");
            if (!queryParts[0].equalsIgnoreCase("SELECT")){// || !queryParts[2].equalsIgnoreCase("FROM")) {
                throw new Exception("Invalid SELECT command. Please use the format: SELECT <columns> FROM <table_name> [WHERE <condition>]");
            }
            String query = queryParts[1].trim();
            String[] selectedColumns;
            if(queryParts.length>4 || (queryParts.length==4 && query.contains(","))){
                selectedColumns = new String[] {"rowid", "*"};;
            } else{
                selectedColumns = null;
            }
            // System.out.println(Arrays.toString(selectedColumns));

            String tableName = queryParts[queryParts.length-1];
            //  String[] selectedColumns = queryParts[1].equals("*") ? null : queryParts[1].split(",");
            //  String tableName = queryParts[3];

            List<Column> columns = loadColumnsFromMetadata(tableName);
            if (columns.isEmpty()) {
                throw new Exception("Table " + tableName + " does not exist or has no columns.");
            }

            String[][] tableData = convertTableTo2DArray(tableName, columns.size());
            //System.out.println(Arrays.deepToString(tableData));
            boolean containsRowID = false;
            boolean containsAsterisk = false;

            if (selectedColumns != null && selectedColumns.length == 2) {
                for (String column : selectedColumns) {
                    if (column.equalsIgnoreCase("RowID")) {
                        containsRowID = true;
                    }
                    if (column.equalsIgnoreCase("*")) {
                        containsAsterisk = true;
                    }
                }
            }

            List<Integer> columnIndexes;

            columnIndexes = new ArrayList<>();
            for (int i = 0; i < columns.size(); i++) {
                columnIndexes.add(i + 1);
            }
            if (in.contains("rowid")) {
                System.out.print("rowid" + "\t");
            }
            for (int index : columnIndexes) {
                System.out.print(columns.get(index - 1).getName() + "\t");
            }
            System.out.println();
            int ro=1;
            for (int i = tableData.length-1;i >= 0; i--) {
                String[] row = tableData[i];
                if (row.length != columns.size() + 1) {
                    continue;
                }

                if (condition != null && !evaluateCondition(columns, row, condition)) {
                    continue;
                }

                if (!Objects.equals(row[0], "0")) {
                    continue;
                }
                if ((condition == null && containsAsterisk && containsRowID)) {
                    System.out.print(ro +"\t");
                    int count = 0;
                    for (int index : columnIndexes) {
                        if (in.contains("rowid") && count == 0) {
                            System.out.print("\t");
                            count++;
                        }
                        System.out.print(row[index] + "\t");
                    }
                    ro=ro+1;
                    System.out.println();
                }
                else {
                    for (int index : columnIndexes) {
                        System.out.print(row[index] + "\t");
                    }
                    System.out.println();
                }
            }

        } catch (Exception e) {
            System.out.println("Error during SELECT operation: " + e.getMessage());
            e.printStackTrace();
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

    private List<Integer> getColumnIndexes(List<Column> columns, String[] selectedColumns) throws Exception {
        List<Integer> indexes = new ArrayList<>();
        for (String colName : selectedColumns) {
            boolean found = false;
            for (int i = 0; i < columns.size(); i++) {
                if (columns.get(i).getName().equalsIgnoreCase(colName.trim())) {
                    indexes.add(i + 1);
                    found = true;
                    break;
                }
            }
            if (!found) {
                throw new Exception("Column " + colName + " does not exist in the table.");
            }
        }
        return indexes;
    }

    private boolean evaluateCondition(List<Column> columns, String[] row, String condition) throws Exception {
        String operator = null;
        boolean negateCondition = false;

        // Check for NOT operator

        boolean conditionResult = true; // default value for AND operations (if no logical operators)
        // Check for logical operators AND / OR
        String[] conditions = null;
        String logicalOperator = null;
        if (condition.contains("AND")) {
            logicalOperator = "AND";
            conditions = condition.split("AND");
        } else if (condition.contains("OR")) {
            logicalOperator = "OR";
            conditions = condition.split("OR");
            conditionResult = true;
        } else if (condition.contains("and")) {
            logicalOperator = "AND";
            conditions = condition.split("and");
            //conditions = new String[]{condition};
        } else if (condition.contains("or")) {
            logicalOperator = "OR";
            conditions = condition.split("or");
            conditionResult = true;
        } else{
            conditions = new String[]{condition};
        }


         // default value for AND operations (if no logical operators)

        for (String cond : conditions) {
            if (cond.contains("NOT")){
                negateCondition = true;
                //  System.out.println("condition has not");
                cond = cond.replace("NOT", "").trim(); // Remove 'NOT' for further processing
            }
            if (cond.contains("not")){
                negateCondition = true;
                //  System.out.println("condition has not");
                cond = cond.replace("not", "").trim(); // Remove 'NOT' for further processing
            }

            cond = cond.trim();
            if (cond.contains(">=")) {
                operator = ">=";
            } else if (cond.contains("<=")) {
                operator = "<=";
            } else if (cond.contains(">")) {
                operator = ">";
            } else if (cond.contains("<")) {
                operator = "<";
            } else if (cond.contains("!=")) {
                operator = "!=";
                //System.out.println("not coming here");
            } else if (cond.contains("=")) {
                operator = "=";
            } else if (cond.contains("<>")) {
                operator = "<>";
            } else {
                throw new Exception("Invalid WHERE clause condition: " + condition);
            }
          //  System.out.println("operator: " + operator);
            String[] parts = cond.split(operator);
            if (parts.length != 2) {
                throw new Exception("Invalid WHERE clause condition: " + condition);
            }

            String columnName = parts[0].trim();
            String value = parts[1].trim();

            // Find the column index
            int columnIndex = -1;
            for (int i = 0; i < columns.size(); i++) {
                if (columns.get(i).getName().equalsIgnoreCase(columnName)) {
                    columnIndex = i + 1; // Since column index starts from 1 in the row
                    break;
                }
            }

           // System.out.println("columnIndex"+columnIndex);
            if (columnIndex == -1) {
                throw new Exception("Column " + columnName + " does not exist in the table.");
            }

            String rowValue = row[columnIndex].trim();
            //System.out.println(value+"rownumeric conditionnumeric"+rowValue);
            try {
                double rowNumericValue = Double.parseDouble(rowValue);
                double conditionNumericValue = Double.parseDouble(value);
               // System.out.println(rowNumericValue+"rownumeric conditionnumeric"+conditionNumericValue);
                boolean conditionSatisfied = false;
                switch (operator) {
                    case "=":
                        conditionSatisfied = rowNumericValue == conditionNumericValue;
                        break;
                    case ">":
                        conditionSatisfied = rowNumericValue > conditionNumericValue;
                        break;
                    case "<":
                        conditionSatisfied = rowNumericValue < conditionNumericValue;
                        break;
                    case ">=":
                        conditionSatisfied = rowNumericValue >= conditionNumericValue;
                        break;
                    case "!=":
                        conditionSatisfied = rowNumericValue != conditionNumericValue;
                      //  System.out.println("not coming here");
                        break;
                    case "<>":
                        conditionSatisfied = rowNumericValue != conditionNumericValue;
                        break;
                    case "<=":
                        conditionSatisfied = rowNumericValue <= conditionNumericValue;
                        break;
                }

                // Apply negation if required (for NOT operator)
                if (negateCondition) {
                    conditionSatisfied = !conditionSatisfied;
                }

                // Combine the results based on logical operator (AND/OR)
                if (logicalOperator != null) {
                    if (logicalOperator.equals("AND")) {
                        conditionResult = conditionResult && conditionSatisfied;
                    } else if (logicalOperator.equals("OR")) {
                        conditionResult = conditionResult || conditionSatisfied;
                    }
                } else {
                    // If there's no logical operator, just return the current condition result
                    conditionResult = conditionSatisfied;
                }
            } catch (NumberFormatException e) {
                // Handle non-numeric values (string comparison)
                //System.out.println("Number format exception block");
                boolean conditionSatisfied = false;
                switch (operator) {
                    case "=":
                        conditionSatisfied = rowValue.equals(value);
                        //System.out.println("coming TO = here");
                        break;

                    case "!=":
                        conditionSatisfied = !rowValue.equals(value);
                        break;
                    case "<>":
                        conditionSatisfied = !rowValue.equals(value);
                        break;

                    case ">":
                        conditionSatisfied = rowValue.compareTo(value) > 0;
                        break;
                    case "<":
                        conditionSatisfied = rowValue.compareTo(value) < 0;
                        break;
                    case ">=":
                        conditionSatisfied = rowValue.compareTo(value) >= 0;
                        break;
                    case "<=":
                        conditionSatisfied = rowValue.compareTo(value) <= 0;
                        break;
                }

                // Apply negation if required (for NOT operator)
                if (negateCondition) {
                    conditionSatisfied = !conditionSatisfied;
                }
                //System.out.println("conditionsatisfies"+conditionSatisfied);
                // Combine the results based on logical operator (AND/OR)
                if (logicalOperator != null) {
                    if (logicalOperator.equals("AND")) {
                        conditionResult = conditionResult && conditionSatisfied;
                    } else if (logicalOperator.equals("OR")) {
                        conditionResult = conditionResult || conditionSatisfied;
                    }
                } else {
                    // If there's no logical operator, just return the current condition result
                    conditionResult = conditionSatisfied;
                }
            }
        }

        return conditionResult;
    }




    private String[][] convertTableTo2DArray(String tableName, int expectedColumns) throws IOException {
        File tableFile = new File("data/tableData/" + tableName + ".tbl");
        if (!tableFile.exists()) {
            throw new IOException("Table file " + tableName + " does not exist.");
        }

        List<String[]> tableData = new ArrayList<>();

        try (RandomAccessFile tableRaf = new RandomAccessFile(tableFile, "r")) {
            byte[] page = new byte[512];
            int bytesRead = tableRaf.read(page);

            if (bytesRead == -1) {
                throw new IOException("Failed to read the table file: " + tableName);
            }

            int cellStart = 0;
            while (cellStart < bytesRead) {
                List<String> row = new ArrayList<>();

                while (cellStart < bytesRead) {
                    StringBuilder value = new StringBuilder();

                    while (cellStart < bytesRead && page[cellStart] != 0x7C && page[cellStart] != 0x00) {
                        value.append((char) page[cellStart]);
                        cellStart++;
                    }

                    String parsedValue = value.toString().trim();
                    if (!parsedValue.isEmpty()) {
                        row.add(parsedValue);
                    }

                    if (cellStart < bytesRead && page[cellStart] == 0x7C) {
                        cellStart++;
                    }

                    if (row.size() == expectedColumns + 1) {
                        tableData.add(row.toArray(new String[0]));
                        row = new ArrayList<>();
                    }

                    if (cellStart >= bytesRead || page[cellStart] == 0x00) {
                        break;
                    }
                }



                if (!row.isEmpty()) {
                    tableData.add(row.toArray(new String[0]));
                }

                while (cellStart < bytesRead && page[cellStart] == 0x00) {
                    cellStart++;
                }
            }

        }

        String[][] resultArray = tableData.toArray(new String[0][0]);
        return resultArray;
    }


    static class Column {
        private final String name;
        private final String dataType;
        private final boolean isNotNull;

        public Column(String name, String dataType, boolean isNotNull) {
            this.name = name;
            this.dataType = dataType;
            this.isNotNull = isNotNull;
        }

        public String getName() {
            return name;
        }

        public String getDataType() {
            return dataType;
        }

        public boolean isNotNull() {
            return isNotNull;
        }
    }
}
