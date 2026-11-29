package ua.sumdu.guestbook;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Єдине місце, де задано JDBC URL бази даних.
 * Файл БД: ./data/guest.mv.db відносно робочого каталогу (каталогу, з якого запущено mvn).
 */
public final class Db {

    public static final String URL = "jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE";
    private static final String USER = "sa";
    private static final String PASSWORD = "";

    private Db() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
