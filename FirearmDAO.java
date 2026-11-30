import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FirearmDAO{
    //CREATE
    public void addFirearm(Firearm firearm) throws SQLException {
        String create_query = "INSERT INTO firearms (gun_no, serialno, maker, model, guntype, regref, recdate) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try(Connection conn = DBConnection.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(create_query);

            stmt.setString(1, firearm.getGunNo());
            stmt.setString(2, firearm.getSerialNo());
            stmt.setString(3, firearm.getMaker());
            stmt.setString(4, firearm.getModel());
            stmt.setString(5, firearm.getGunType());
            stmt.setString(6, firearm.getRegRef());
            stmt.setDate(7, java.sql.Date.valueOf(firearm.getRecDate()));

            stmt.executeUpdate();

            System.out.println("Firearm created.");
        }
        catch(Exception e) {
            System.out.println("Failed to add firearm. Please try again.");
            e.printStackTrace();
        }
    }
    // READ ONE
    public Firearm getFirearm(String gunNo) throws SQLException {
        String read_one_query = "SELECT * FROM firearms WHERE gun_no = ?";
        try (Connection conn = DBConnection.getConnection()) {
             PreparedStatement stmt = conn.prepareStatement(read_one_query);
            stmt.setString(1, gunNo);
            ResultSet rs = stmt.executeQuery();

            if(rs.next()) {
                Firearm f = new Firearm(
                    rs.getString("gun_no"),
                    rs.getString("serialno"),
                    rs.getString("maker"),
                    rs.getString("model"),
                    rs.getString("guntype"),
                    rs.getString("regref"),
                    rs.getDate("recdate").toLocalDate()
                );
                return f;
            }
            return null;
        }
    }

    //READ ALL
    public List<Firearm> getAllFirearms() throws SQLException {
        List<Firearm> firearms = new ArrayList<>();
        String read_all_query = "SELECT * FROM firearms ORDER BY serialno, maker, model, regref";

        try (Connection conn = DBConnection.getConnection()) {
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(read_all_query);
            while(rs.next()){
                Firearm f = new Firearm(
                    rs.getString("gun_no"),
                    rs.getString("serialno"),
                    rs.getString("maker"),
                    rs.getString("model"),
                    rs.getString("guntype"),
                    rs.getString("regref"),
                    rs.getDate("recdate").toLocalDate()
                );
                firearms.add(f);
            }
            rs.close();
            stmt.close();
            conn.close();
        }
        return firearms;
    }

    // UPDATE
    public void updateFirearm(Firearm firearm) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            String update_query = "UPDATE firearms SET serialno = ?, maker = ?, model = ?, guntype = ?, regref = ?, recdate = ?" + 
                   " WHERE gun_no = ?";
            PreparedStatement stmt = conn.prepareStatement(update_query);
            stmt.setString(1, firearm.getGunType());
            stmt.setString(2, firearm.getSerialNo());
            stmt.setString(3, firearm.getMaker());
            stmt.setString(4, firearm.getModel());
            stmt.setString(5, firearm.getRegRef());
            stmt.setDate(6, java.sql.Date.valueOf(firearm.getRecDate()));
            stmt.setString(7, firearm.getGunNo());
            
            int rowsUpdated = stmt.executeUpdate();

            if (rowsUpdated > 0) {
                System.out.println("Firearm successfully updated.");
            } else {
                System.out.println("No firearm found with that reference.");
            }
        }
        catch (Exception e){
            System.out.println("Error updating firearm.");
            e.printStackTrace();
        }
    }

    // DELETE
    public void deleteFirearm(String gunNo) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            //Check if the firearm has associated applications
            String check_query = "SELECT COUNT(*) FROM applications WHERE gun_no = ?";
            PreparedStatement check = conn.prepareStatement(check_query);

            check.setString(1, gunNo);

            ResultSet rs = check.executeQuery();
            rs.next();

            int applicationCount = rs.getInt(1);

            if (applicationCount > 0) {
                System.out.println("Cannot delete firearm. Associated applications exist.");
                return;
            }

            //Delete a firearm record if no associated applications exist
            String delete_query = "DELETE FROM firearms WHERE gun_no = ?";
            PreparedStatement stmt = conn.prepareStatement(delete_query);
            stmt.setString(1, gunNo);
            int rowsDeleted = stmt.executeUpdate();
            if (rowsDeleted > 0){
                System.out.println("Firearm is successfully deleted.");
            } else {
                System.out.println("No firearm found.");
            }
        } 
        catch (Exception e) {
            System.out.println("Error deleting firearm.");
            e.printStackTrace();
        }
    }

    // SEARCH
    public List<Firearm> searchFirearms(String keyword) throws SQLException {
        List<Firearm> firearms = new ArrayList<>();
        String search_query = "SELECT * FROM FIREARMS WHERE " +
            "gun_no LIKE ? OR " +
            "serialno LIKE ? OR " +
            "maker LIKE ? OR " +
            "model LIKE ? OR " +
            "guntype LIKE ? OR " +
            "regref LIKE ? " +
            "ORDER BY maker, model, serialno, gun_no";
        
        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(search_query);
            String searchValue = "%" + keyword + "%";
            for (int i = 1; i <= 6; i++){
                stmt.setString(i, searchValue);
            }

            try (ResultSet rs = stmt.executeQuery()){
                while(rs.next()){
                    Firearm f = new Firearm(
                        rs.getString("gun_no"),
                        rs.getString("serialno"),
                        rs.getString("maker"),
                        rs.getString("model"),
                        rs.getString("guntype"),
                        rs.getString("regref"),
                        rs.getDate("recdate").toLocalDate()
                    );
                    firearms.add(f);
                }
            }
        }
        return firearms;
    }
}