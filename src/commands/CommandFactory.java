package commands;

public class CommandFactory {
    public static BaseCommand getCommand(String userInput) {
        if (userInput.toUpperCase().startsWith("CREATE TABLE")) {
            return new CreateTable();
        }
        if (userInput.toUpperCase().startsWith("CREATE INDEX")) {
            return new CreateIndex();
        }
        if(userInput.equalsIgnoreCase("SHOW TABLES")) {
            return new ShowTables();
        }
        if(userInput.toUpperCase().startsWith("DROP INDEX")) {
            return new DropIndex();
        }
        if(userInput.toUpperCase().startsWith("DROP TABLE")) {
            return new dropTable();
        }
        if (userInput.toUpperCase().startsWith("INSERT INTO")) {
            return new Insert();
        }
        if (userInput.toUpperCase().startsWith("DELETE")) {
            return new Delete();
        }
        if (userInput.toUpperCase().startsWith("SELECT")) {
            return new Select();
        }
        if (userInput.toUpperCase().startsWith("UPDATE")) {
            return new UpdateTable();
        }
	    if (userInput.toUpperCase().startsWith("HELP")&& userInput.endsWith(";")) {
            return new Help();
        }
        return null; // Invalid command
    }
}
