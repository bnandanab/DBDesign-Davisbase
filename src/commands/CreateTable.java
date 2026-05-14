package commands;

import java.io.*;
import java.util.*;

public class CreateTable implements BaseCommand {
    @Override


    public void execute(String in) {
        try {
            initializeSystemTables();
            String tblName = getTableName(in);
            List<columns> tblColumns = getColumnDef(in);

            File dataDir = new File("data/tableData");
            if (!dataDir.exists()) {
                if (!dataDir.mkdir()) {
                    throw new IOException("Failed to create 'tableData' directory.");
                }
            }

            File tblFile = new File(dataDir, tblName + ".tbl");

            if (!tableExists(tblName)) {
                System.out.println("Updating metadata....");
                addTableToMetadata(tblName, tblColumns);
                System.out.println("Added table to DavisBase");
                for (columns column : tblColumns) {
                    System.out.println("Added Column " + column.getName());
                }

                if (tblFile.createNewFile()) {
                    storeTableName(tblName,null);
                    byte[] page = new byte[512];
                    int startOfCellContent = 512; // Assume free space starts at the end of the page

                    page[0x00] = 0x0d; // Leaf page
                    page[0x01] = 0x00; // Unused
                    page[0x02] = 0x00; // Number of cells (High byte)
                    page[0x03] = 0x00; // Number of cells (Low byte)
                    page[0x04] = (byte) ((startOfCellContent >> 8) & 0xFF); // Start of cell content (High byte)
                    page[0x05] = (byte) (startOfCellContent & 0xFF);        // Start of cell content (Low byte)
                    page[0x06] = 0x00; // Unused
                    page[0x07] = 0x00;
                    page[0x08] = 0x00;
                    page[0x09] = 0x00;
                    page[0x0A] = 0x00; // Root page reference
                    page[0x0B] = 0x00;
                    page[0x0C] = (byte) 0xFF; // Parent page pointer
                    page[0x0D] = (byte) 0xFF;
                    page[0x0E] = (byte) 0xFF; // Right sibling pointer
                    page[0x0F] = (byte) 0xFF;

                    try (FileOutputStream fos = new FileOutputStream(tblFile)) {
                        fos.write(page);
                    }
                    System.out.println(tblName + ".tbl is now created.");
                } else {
                    throw new IOException("Table file " + tblName + ".tbl already exists or cannot be created.");
                }
                for (columns column : tblColumns) {
                    if (column.isPK()) {
                        createIndexFile(tblName, column);
                    }
                }

            } else {
                System.out.println("Table " + tblName + " already exists. Please try again with a valid name.");
            }

        } catch (Exception e) {
            System.out.println("Error during creation of table: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String getTableName(String in) throws Exception {
        String[] split = in.split("\\s+");
        if (split.length < 3 || !(split[0].equalsIgnoreCase("CREATE")) || !(split[1].equalsIgnoreCase("TABLE"))) {
            throw new Exception("Invalid CREATE TABLE command. Please try again.");
        }
        String value= split[2].split("\\(")[0].trim();
        return value;
    }

    private void initializeSystemTables() throws IOException {
        if (!tableExists("davisbase_tables")) {
            System.out.println("Initializing system table: davisbase_tables");
            createSystemTable("davisbase_tables");
        }
        if (!tableExists("davisbase_columns")) {
            System.out.println("Initializing system table: davisbase_columns");
            createSystemTable("davisbase_columns");
        }
    }

    private void createSystemTable(String tableName) throws IOException {
        File tblFile = new File("data/tableData/" + tableName + ".tbl");
        if (tblFile.createNewFile()) {
            byte[] page = new byte[512];
            int startOfCellContent = 512;

            page[0x00] = 0x0d; // Leaf page
            page[0x01] = 0x00; // Unused
            page[0x02] = 0x00; // Number of cells (High byte)
            page[0x03] = 0x00; // Number of cells (Low byte)
            page[0x04] = (byte) ((startOfCellContent >> 8) & 0xFF); // Start of cell content (High byte)
            page[0x05] = (byte) (startOfCellContent & 0xFF);        // Start of cell content (Low byte)
            page[0x06] = 0x00; // Unused
            page[0x07] = 0x00;
            page[0x08] = 0x00;
            page[0x09] = 0x00;
            page[0x0A] = 0x00; // Root page reference
            page[0x0B] = 0x00;
            page[0x0C] = (byte) 0xFF; // Parent page pointer
            page[0x0D] = (byte) 0xFF;
            page[0x0E] = (byte) 0xFF; // Right sibling pointer
            page[0x0F] = (byte) 0xFF;

            try (FileOutputStream fos = new FileOutputStream(tblFile)) {
                fos.write(page);
            }
        }
    }

    private void addTableToMetadata(String tblName, List<columns> tblColumns) throws IOException {
        addRecordToPage("davisbase_tables", new String[]{
                Integer.toString(getNextRowId("davisbase_tables")),
                tblName,
                "0" // Initial record count
        });

        int tableRowId = getNextRowId("davisbase_tables") - 1;
        for (int i = 0; i < tblColumns.size(); i++) {
            columns column = tblColumns.get(i);
            addRecordToPage("davisbase_columns", new String[]{
                    Integer.toString(getNextRowId("davisbase_columns")),
                    column.getName(),
                    Integer.toString(tableRowId),
                    tblName,
                    column.getDatatype(),
                    Integer.toString(i + 1),
                    column.isIsnotnull() ? "1" : "0"
            });
        }
        File columnsFile = new File("data/tableData/davisbase_columns.tbl");
        try (RandomAccessFile raf = new RandomAccessFile(columnsFile, "r")) {
            byte[] page = new byte[512];
            while (raf.read(page) != -1) {
                int numCells = (page[0x02] << 8) | (page[0x03] & 0xFF);
                for (int i = 0; i < numCells; i++) {
                    int cellOffset = ((page[16 + i * 2] & 0xFF) << 8) | (page[17 + i * 2] & 0xFF);
                    String[] record = new String(page, cellOffset, page.length - cellOffset).split("\\|");
                }
            }
        }
    }

    private void addRecordToPage(String tableName, String[] values) throws IOException {
        File tableFile = new File("data/tableData/" + tableName + ".tbl");
        try (RandomAccessFile raf = new RandomAccessFile(tableFile, "rw")) {
            byte[] page = new byte[512];
            raf.read(page);

            int numCells = (page[0x02] << 8) | (page[0x03] & 0xFF);
            int startOfCellContent = (page[0x04] << 8) | (page[0x05] & 0xFF);

            String record = String.join("|", values);
            byte[] recordBytes = record.getBytes();
            int recordSize = recordBytes.length;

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

    private int getNextRowId(String tableName) throws IOException {
        File tableFile = new File("data/tableData/" + tableName + ".tbl");
        if (!tableFile.exists()) return 1;

        try (RandomAccessFile raf = new RandomAccessFile(tableFile, "r")) {
            byte[] page = new byte[512];
            raf.read(page);

            int numCells = (page[0x02] << 8) | (page[0x03] & 0xFF);
            int highestRowId = 0;

            for (int i = 0; i < numCells; i++) {
                int cellOffset = ((page[16 + i * 2] & 0xFF) << 8) | (page[17 + i * 2] & 0xFF);
                String record = new String(page, cellOffset, page.length - cellOffset).split("\\|", 2)[0];
                highestRowId = Math.max(highestRowId, Integer.parseInt(record));
            }
            return highestRowId + 1;
        }
    }

    private List<columns> getColumnDef(String in) throws Exception {
        int startIndex = in.indexOf('(');
        int endIndex = in.indexOf(')');
        if (startIndex == -1 || endIndex == -1 || endIndex < startIndex) {
            throw new Exception("Invalid Column Definitions. Please try again.");
        }
        String[] columns = in.substring(startIndex + 1, endIndex).split(",");
        List<columns> tblColumns = new ArrayList<>();
        for (String column : columns) {
            String[] eachColumn = column.trim().split("\\s+");
            if (eachColumn.length < 2) {
                throw new Exception("Invalid Column Definitions. Please try again.");
            }
            String name = eachColumn[0];
            String dataType = eachColumn[1];
            boolean isPK = column.toUpperCase().contains("PRIMARY KEY");
            boolean isNotNull = column.toUpperCase().contains("NOT NULL");

            tblColumns.add(new columns(name, dataType, isPK, isNotNull));
        }
        return tblColumns;
    }

    private boolean tableExists(String name) {
        File tblFile = new File("data/tableData/" + name + ".tbl");
        return tblFile.exists();
    }

    private void createIndexFile(String tblName, columns primaryKeyColumn) throws IOException {
        File dataDir = new File("data/indexData");
        if (!dataDir.exists()) {
            if (!dataDir.mkdir()) {
                throw new IOException("Failed to create 'indexData' directory.");
            }
        }

        File indexFile = new File(dataDir, tblName + "_" + primaryKeyColumn.getName() + ".ndx");

        if (!indexFile.exists()) {
            if (indexFile.createNewFile()) {
                byte[] page = new byte[512];
                int startOfCellContent = 512;
                updateIndexInTABLE_LIST_FILE(tblName, tblName + "_" + primaryKeyColumn.getName());

                page[0x00] = 0x0A; // Index leaf page type
                page[0x01] = 0x00; // Unused
                page[0x02] = 0x00; // Number of cells (High byte)
                page[0x03] = 0x00; // Number of cells (Low byte)
                page[0x04] = (byte) ((startOfCellContent >> 8) & 0xFF); // Start of cell content (High byte)
                page[0x05] = (byte) (startOfCellContent & 0xFF);        // Start of cell content (Low byte)
                page[0x06] = 0x00; // Unused
                page[0x07] = 0x00;
                page[0x08] = 0x00;
                page[0x09] = 0x00;
                page[0x0A] = 0x00; // Root page reference
                page[0x0B] = 0x00;
                page[0x0C] = (byte) 0xFF; // Parent page pointer
                page[0x0D] = (byte) 0xFF;
                page[0x0E] = (byte) 0xFF; // Right sibling pointer
                page[0x0F] = (byte) 0xFF;

                try (FileOutputStream fos = new FileOutputStream(indexFile)) {
                    fos.write(page);
                }
                System.out.println("Index file " + indexFile.getName() + " created successfully.");
            } else {
                throw new IOException("Index file " + indexFile.getName() + " already exists or cannot be created.");
            }
        } else {
            System.out.println("Index file " + indexFile.getName() + " already exists.");
        }
    }
    private void storeTableName(String tblName, String indexName) {

        try (BufferedWriter writer = new BufferedWriter(new FileWriter("data/tables_list.txt", true))) {
            writer.write(tblName+ "," + indexName);
            writer.newLine(); // Newline to separate table names
        } catch (IOException e) {
            System.out.println("Error storing table name: " + e.getMessage());
        }
    }
    public static void updateIndexInTABLE_LIST_FILE(String tblName, String indexName) {
        List<String> lines = new ArrayList<>();
        boolean updated = false;

        try (BufferedReader reader = new BufferedReader(new FileReader("data/tables_list.txt"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");

                if (parts[0].equals(tblName) && (parts.length == 1 || parts[1].equals("null") || parts[1].isEmpty())) {
                    line = tblName + "," + indexName;
                    updated = true;
                }
                lines.add(line);
            }
        } catch (IOException e) {
            System.out.println("Error reading the table list file: " + e.getMessage());
        }
        if (updated) {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter("data/tables_list.txt"))) {
                for (String line : lines) {
                    writer.write(line);
                    writer.newLine();
                }
            } catch (IOException e) {
                System.out.println("Error writing to the table list file: " + e.getMessage());
            }
            System.out.println("Table " + tblName + " updated with index " + indexName);
        } else {
            System.out.println("No table found to update or already has a valid index.");
        }
    }

    private class columns {
        private String name;
        private String datatype;
        private boolean isPK;
        private boolean isnotnull;

        public columns(String name, String datatype, boolean isPK, boolean isnotnull) {
            this.name = name;
            this.datatype = datatype;
            this.isPK = isPK;
            this.isnotnull = isnotnull;
        }

        public String getName() {
            return name;
        }

        public String getDatatype() {
            return datatype;
        }

        public boolean isPK() {
            return isPK;
        }

        public boolean isIsnotnull() {
            return isnotnull;
        }
    }
}
