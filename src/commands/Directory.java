package commands;
import java.io.*;
import java.util.List;

public class Directory {
    static final String catalogDirpath = "data/catalogData";
    static final String tableDirpath = "data/tableData";
    static final String indexDirpath = "data/indexData";
    static String davisBaseTables = "davisbase_tables";
    static String davisBaseColumns = "davisbase_columns";

    public static void createDataDirectory(File dataDirectory) throws IOException {
        try{
            if (!dataDirectory.exists()){
                if (dataDirectory.mkdir()){
                    createOtherDirecroties();
                    createCatalogDirectory();
                }
            }
            else {
                createOtherDirecroties();
                createCatalogDirectory();
            }
        }catch (Exception e) {
            System.out.println("Unable to create data directory");
        }
    }

    public static void createOtherDirecroties() throws IOException {
        File tableDataDir = new File(tableDirpath);
        if (!tableDataDir.exists()){
            if (!tableDataDir.mkdir()){
                System.out.println("Unable to create table data directory");
            }
        }

        File indexDataDir = new File(indexDirpath);
        if (!indexDataDir.exists()){
            if (!indexDataDir.mkdir()){
                System.out.println("Unable to create index data directory");
            }
        }
    }

    public static void createCatalogDirectory() throws IOException {

        File catalogDir = new File(catalogDirpath);

        if (!catalogDir.exists()){
            if (!catalogDir.mkdir()){
                System.out.println("Unable to create catalog directory");
            }
            System.out.println("Catalog directory created");
//            createCatalogTables();
        }
    }

    public static void createCatalogTables() throws IOException {
        File davisBaseTablesFile = new File(catalogDirpath + "/" + davisBaseTables + ".tbl");
        boolean isTableExist = davisBaseTablesFile.exists();

        File davisBaseColumnsFile = new File(catalogDirpath + "/" + davisBaseColumns + ".tbl");
        boolean isColumnExist = davisBaseColumnsFile.exists();

        // creating davisbase_tables catalog file
        CreateCatalogTable createCatalogTableObj = new CreateCatalogTable();
        String tblName1 = "davisbase_tables";
        String columns1 = "(rowid INT,table_name TEXT,record_count INT)";
        createCatalogTableObj.executeCatalog(tblName1, columns1, catalogDirpath);

        // creating davisbase_columns catalog file
        String tblName2 = "davisbase_columns";
        String columns2 = "(rowid INT,column_name TEXT,table_rowid INT,table_name TEXT," +
                "data_type TEXT,ordinal_position TINYINT,is_nullable TINYINT)";
        createCatalogTableObj.executeCatalog(tblName2, columns2, catalogDirpath);
    }
}
