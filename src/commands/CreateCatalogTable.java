package commands;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class CreateCatalogTable {

    public void executeCatalog(String tblName, String in, String catalogDirpath) {
        try {
//            String tblName = getTableName(in);
            List<CreateCatalogTable.catalogTableColumns> tblColumns = getColumnDef(in);

            // Ensure the 'data' directory exists
            File dataDir = new File(catalogDirpath);
//            if (!dataDir.exists()) {
//                if (!dataDir.mkdir()) {
//                    throw new IOException("Failed to create 'data' directory.");
//                }
//            }
            //System.out.println("Current working directory: " + new File("").getAbsolutePath());
            //System.out.println("Data directory absolute path: " + dataDir.getAbsolutePath());

            // File path for the table file in the 'data' directory
            File tblFile = new File(dataDir, tblName + ".tbl");

            if (!tableExists(tblName, catalogDirpath)) {
//                System.out.println("Updating metadata....");
                System.out.println("Added table to DavisBase");
//                for (CreateTable.columns column : tblColumns) {
//                    System.out.println("Added Column " + column.getName());
//                }

                if (tblFile.createNewFile()) {
                    byte[] page = new byte[512];
                    int startOfCellContent = 512; // Assume free space starts at the end of the page

                    // Page Header (first 16 bytes)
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

                    // Write the initialized page to the file
                    try (FileOutputStream fos = new FileOutputStream(tblFile)) {
                        fos.write(page);
                    }
                    System.out.println(tblName + ".tbl is now created.");
                } else {
                    throw new IOException("Table file " + tblName + ".tbl already exists or cannot be created.");
                }
            } else {
                System.out.println("Table " + tblName + " already exists. Please try again with a valid name.");
            }

        } catch (Exception e) {
            System.out.println("Error during creation of table: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private List<CreateCatalogTable.catalogTableColumns> getColumnDef(String in) throws Exception {
        int startIndex = in.indexOf('(');
        int endIndex = in.indexOf(')');
        if (startIndex == -1 || endIndex == -1 || endIndex < startIndex) {
            throw new Exception("Invalid Column Definitions. Please try again.");
        }
        String[] columns = in.substring(startIndex + 1, endIndex).split(",");
        List<CreateCatalogTable.catalogTableColumns> tblColumns = new ArrayList<>();
        for (String column : columns) {
            String[] eachColumn = column.trim().split("\\s+");
            String name = eachColumn[0];
            String dataType = eachColumn[1];
            tblColumns.add(new catalogTableColumns(name, dataType));
        }
        return tblColumns;
    }

    private boolean tableExists(String name, String catalogDirpath) {
        File tblFile = new File(catalogDirpath + "/" + name + ".tbl");
        return tblFile.exists();
    }

    private class catalogTableColumns {
        private String name;
        private String datatype;

        public catalogTableColumns(String name, String datatype) {
            this.name = name;
            this.datatype = datatype;
        }
    }
}
