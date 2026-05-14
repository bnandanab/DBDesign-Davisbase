package commands;

import static java.lang.System.out;

public class Help implements BaseCommand {

    @Override
    public void execute(String command) {
        out.println("SUPPORTED COMMANDS\n");
        out.println("All commands below are case insensitive\n");
        out.println("SHOW TABLES;\n");
        out.println("\tDisplay the names of all tables.\n");
        out.println("CREATE TABLE <table_name> ( <column_name> <data_type> [NOT_NULL] [PRIMARY_KEY]);\n");
        out.println("\tCreates a table with the columns, datatypes, and constraints  \n");
        out.println("CREATE INDEX <index_name> ON TABLENAME (COLUMN_NAME);\n");
        out.println("\tCreates a INDEX with the rowid and column_name on tablename  \n");
        out.println("SELECT column_list FROM table_name [WHERE condition];\n");
        out.println("SELECT * FROM table_name [WHERE condition];\n");
        out.println("Select RowID,* from tablename\n");
        out.println("select * from tablename where columnname condition value\n");
        out.println("select * from tablename where !columname condition vallue\n");
        out.println("select * from tablename where column_name condition value and columname condition value\n");
        out.println("SELECT * ROM table_name WHERE column_name1 > value1 OR NOT column_name2 >= value2; \n");
        //out.println("\tDisplay table records whose where optional condition \n");
        out.println("\tDisplay all table records whose where optional condition \n");
        out.println("INSERT INTO table_name VALUES (value1, value2, ...);\n");
        out.println("\tInsert new record into the table. \n");
        out.println("INSERT INTO (column1, column2, ...) table_name VALUES (value1, value2, ...);\n");
        out.println("\tInsert new record into the table. but values only to be specified columns \n");
        out.println("UPDATE <table_name> SET <column_name> = <value> [WHERE <condition>];");
        out.println("\tModify records data whose optional <condition> is\n");
        out.println("DROP TABLE table_name;");
        out.println("\tRemove table data (i.e. all records) and its schema.\n");
        out.println("DROP INDEX INDEX_NAME ON table_name;");
        out.println("\tRemove INDEX data and its schema.\n");
        out.println("DELETE FROM TABLE <table_name> [WHERE <condition>];\n");
        out.println("\tDelete records from a table given an optional WHERE condition");
        out.println("HELP;");
        out.println("\tDisplay this help information.\n");
        out.println("EXIT;");
        out.println("\tExit the program.\n");
    }
}

