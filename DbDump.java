import java.sql.*;

public class DbDump {
    public static void main(String[] args) {
        String url = "jdbc:h2:file:./data/wrong-notebook-db";
        String user = "sa";
        String password = "";
        
        try (Connection conn = DriverManager.getConnection(url, user, password)) {
            System.out.println("Connecting to database successful.");
            
            // List tables
            DatabaseMetaData md = conn.getMetaData();
            ResultSet rs = md.getTables(null, null, "%", new String[]{"TABLE"});
            System.out.println("Tables:");
            while (rs.next()) {
                System.out.println(" - " + rs.getString(3));
            }
            
            // Count ErrorItems
            try (Statement stmt = conn.createStatement()) {
                ResultSet rsCount = stmt.executeQuery("SELECT COUNT(*) FROM error_items");
                if (rsCount.next()) {
                    System.out.println("Total ErrorItems: " + rsCount.getInt(1));
                }
                
                // List some items
                ResultSet rsItems = stmt.executeQuery("SELECT id, question_text, user_id FROM error_items LIMIT 10");
                System.out.println("Top 10 ErrorItems:");
                while (rsItems.next()) {
                    System.out.format("ID: %s | User: %s | Question: %s\n", 
                        rsItems.getString("id"), 
                        rsItems.getString("user_id"), 
                        rsItems.getString("question_text").substring(0, Math.min(20, rsItems.getString("question_text").length())));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
