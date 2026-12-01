import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
import java.util.Scanner;

public class FirearmDAO{
    //CREATE
    public void addFirearm() throws SQLException {
        Scanner scanner = new Scanner(System.in);
        String create_query = "INSERT INTO firearms (gun_no, serialno, maker, model, guntype, regref, recdate) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try(Connection conn = DBConnection.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(create_query);
            
            System.out.print("Enter Gun No: ");
            String gunNo = scanner.nextLine();

            System.out.print("Enter Serial No: ");
            String serialNo = scanner.nextLine();

            System.out.print("Enter Maker: ");
            String maker = scanner.nextLine();

            System.out.print("Enter Model: ");
            String model = scanner.nextLine();

            String gunType;
            while (true) {
                System.out.print("Enter Gun Type (Handgun/Shotgun/Rifle/Other): ");
                gunType = scanner.nextLine();

                if (gunType.equals("Handgun") || gunType.equals("Shotgun") || gunType.equals("Rifle") || gunType.equals("Other")) {
                    break;
                }
                System.out.println("Invalid gun type. Please try again.");
            }

            System.out.print("Enter Registration Reference: ");
            String regRef = scanner.nextLine();

            System.out.print("Enter Record Date (YYYY-MM-DD): ");
            LocalDate recDate = LocalDate.parse(scanner.nextLine());

            Firearm f = new Firearm(gunNo, serialNo, maker, model, gunType, regRef, recDate);

            stmt.setString(1, f.getGunNo());
            stmt.setString(2, f.getSerialNo());
            stmt.setString(3, f.getMaker());
            stmt.setString(4, f.getModel());
            stmt.setString(5, f.getGunType());
            stmt.setString(6, f.getRegRef());
            stmt.setDate(7, java.sql.Date.valueOf(f.getRecDate()));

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
    public void updateFirearm() throws SQLException {
        Scanner scanner = new Scanner(System.in);
        String update_query = "UPDATE firearms SET serialno = ?, maker = ?, model = ?, guntype = ?, regref = ?, recdate = ?" + 
            " WHERE gun_no = ?";
        System.out.print("Enter Gun No: ");
        String gunNo = scanner.nextLine();
        if (getFirearm(gunNo) == null) { //Checks if there's a firearm related to that gun number
            System.out.println("Firearm not found.");
            return;
        }
        System.out.print("Enter New Serial No: ");
        String serialNo = scanner.nextLine();

        System.out.print("Enter New Maker: ");
        String maker = scanner.nextLine();

        System.out.print("Enter New Model: ");
        String model = scanner.nextLine();

        String gunType;
            while (true) {
                System.out.print("Enter New Gun Type (Handgun/Shotgun/Rifle/Other): ");
                gunType = scanner.nextLine();

                if (gunType.equals("Handgun") || gunType.equals("Shotgun") || gunType.equals("Rifle") || gunType.equals("Other")) {
                    break;
                }
                System.out.println("Invalid gun type. Please try again.");
            }

        System.out.print("Enter New Registration Reference: ");
        String regRef = scanner.nextLine();

        System.out.print("Enter New Record Date (YYYY-MM-DD): ");
        LocalDate recDate = LocalDate.parse(scanner.nextLine());

        try (Connection conn = DBConnection.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(update_query);
            stmt.setString(1, serialNo);
            stmt.setString(2, maker);
            stmt.setString(3, model);
            stmt.setString(4, gunType);
            stmt.setString(5, regRef);
            stmt.setDate(6, java.sql.Date.valueOf(recDate));
            stmt.setString(7, gunNo);
            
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
    public void deleteFirearm() throws SQLException {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter Gun No to delete: ");
        String gunNo = scanner.nextLine();

        // Check if firearm exists
        if (getFirearm(gunNo) == null) {
            System.out.println("Firearm not found.");
            return;
        }
        String check_query = "SELECT COUNT(*) FROM applications WHERE gun_no = ?";
        try (Connection conn = DBConnection.getConnection()) {
            //Check if the firearm has associated applications
            PreparedStatement check = conn.prepareStatement(check_query);

            check.setString(1, gunNo);

            try (ResultSet rs = check.executeQuery()) {
                rs.next();

                if (rs.getInt(1) > 0) {
                    System.out.println("Cannot delete that firearm. Firearm has existing applications.");
                    return;
                }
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
    public List<Firearm> searchFirearms() throws SQLException {
        Scanner scanner = new Scanner(System.in);
        List<Firearm> firearms = new ArrayList<>();
        System.out.print("Enter search keyword: ");
        String keyword = "%" + scanner.nextLine() + "%";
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