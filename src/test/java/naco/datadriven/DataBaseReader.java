package naco.datadriven;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import naco.reusablecomponent.ConfigReader;

public class DataBaseReader {

    public static List<String> getDatafromDB(String query) throws SQLException {
        ConfigReader config = new ConfigReader();

        String url = config.getDbUrl();
        String user = config.getDbUser();
        String password = config.getDbPassword();

        List<String> states = new ArrayList<>();

        try (Connection con = DriverManager.getConnection(url, user, password);
             Statement s = con.createStatement();
             ResultSet rs = s.executeQuery(query)) {

            while (rs.next()) {
                states.add(rs.getString("StateCode"));
            }
        }
        return states;
    }
}