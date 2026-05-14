package commands;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

import static commands.CreateTable.updateIndexInTABLE_LIST_FILE;//importing this method from createtable

public class CreateIndex implements BaseCommand{
    @Override
    public void execute(String in) {
        //Ex: CREATE INDEX index_name ON table_name (column_name);
        try {
            String indexName = getIndexName(in);
            String tblName = getTableName(in);
            String columnName = getColumnName(in);

            File indexDataDir = new File("data/indexData");
            File tableDataDir = new File("data/tableData");
            File tableFile = new File(tableDataDir, tblName + ".tbl");
            File ndxFile = new File(indexDataDir, indexName + ".ndx");
            List<Column> columns = loadColumnsFromMetadata(tblName);

            if (!tableFile.exists()) {
                System.out.println("Table '" + tblName + "' not found. Cannot create index file.");
            }

            else if (!indexFileExists(indexName)) {
                //new code just added if and else to check creating new index file is for correct tblname or not.
                if(!checkIndexExistForTableOrNot(tblName)){
                    System.out.println("cant create index file because index file not matching with tablename given");
                }
                if(!columndef(tblName,columns,columnName)){
                    System.out.println("cant create index file because columndef not matching with table name given");
                }
                else{
                    System.out.println("Updating metadata....");
                    System.out.println("Added index file to DavisBase");
                    //if created a new index for the correct table then update indexname which was null to present indexname
                    if (ndxFile.createNewFile()) {
                        byte[] page = new byte[512];
                        int startOfCellContent = 512; // Assume free space starts at the end of the page

                    // Page Header (first 16 bytes)
                        // page[0x00] = 0x0a; // Leaf page of index b-tree
                        page[0x00] = 0x0a; // Leaf page of index b-tree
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

                    // Write the initialized page to the file
                        try (FileOutputStream fos = new FileOutputStream(ndxFile)) {
                            fos.write(page);
                        }
                        updateIndexInTABLE_LIST_FILE(tblName, indexName);
                        System.out.println(indexName + ".ndx is now created.");
                    } else {
                        throw new IOException("Index file " + indexName + ".ndx already exists or cannot be created.");
                    }
                }
            } else {
                System.out.println("Index " + indexName + " already exists. Please try again with a valid name.");
            }

        } catch (Exception e) {
            System.out.println("Error during creation of index: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String getIndexName(String in) throws Exception {
        String[] split = in.split("\\s+");
        if (split.length < 3 || !(split[0].equalsIgnoreCase("CREATE")) || !(split[1].equalsIgnoreCase("INDEX"))) {
            throw new Exception("Invalid CREATE INDEX command. Please try again.");
        }
        return split[2];
    }

    private String getTableName(String in) throws Exception {
        String[] split = in.split("\\s+");
        if (split.length < 5 || !(split[3].equalsIgnoreCase("ON"))) {
            throw new Exception("Invalid CREATE INDEX <index_name> ON <table_name> command. Please try again.");
        }
        String value= split[4].split("\\(")[0].trim();
        return value;
    }

    private String getColumnName(String in) throws Exception {
        int startIndex = in.indexOf('(');
        int endIndex = in.indexOf(')');
        if (startIndex == -1 || endIndex == -1 || endIndex < startIndex) {
            throw new Exception("Invalid Column Definition. Please try again.");
        }
        return in.substring(startIndex + 1, endIndex);
    }

    private boolean indexFileExists(String name) {
        File tblFile = new File("data/indexData/" + name + ".ndx");
        return tblFile.exists();
    }
// code for checkIndexExistForTableor Not
    private boolean checkIndexExistForTableOrNot(String tablen) throws Exception {

        File file = new File("data/tables_list.txt");
        if (!file.exists()) {
            System.out.println("File does not exist at the specified path: " + file.getAbsolutePath());
            return false;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader("data/tables_list.txt"))) {
                String line;
                while ((line = reader.readLine()) != null) {

                    String[] parts = line.split(",");

                    if (parts[0].equals(tablen) && parts[1].equals("null")) {//table with no index file no primary ke

                        return true;// Add only the table name (ignore the index)
                    }
                }

            } catch (IOException e) {
                System.out.println("Error reading table names: " + e.getMessage());
            }

        return false;
    }
    private boolean columndef(String tblName,List<Column> columns, String columnName){
        for (Column column : columns) {
            if(column.getName().equals(columnName)){
                return true;
            }
        }
        return false;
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
