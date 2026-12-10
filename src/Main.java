import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        try (Connection conn = DatabaseConnection.getConnection();
             Scanner scanner = new Scanner(System.in)) {

            if (conn == null) {
                System.out.println("NO connection to database :( Aborting application..");
                return;
            }

            mainMenu(conn, scanner);

        } catch (SQLException e) {
            System.out.println("an error occured with the database : " + e.getMessage());
        }
    }

    private static void mainMenu(Connection conn, Scanner scanner) throws SQLException {
        while (true) {
            System.out.println("\n=== Micro-Catchment & Watershed Runoff Management ===");
            System.out.println("1. Run & Save Runoff Simulation (Weighted Land-Cover Rational Method)");
            System.out.println("2. View Simulation History & Risk Summary");
            System.out.println("3. View Basins & Land-Cover Composition");
            System.out.println("4. View Drainage Network & Node Inspection Logs");
            System.out.println("5. Add New Rainfall Event");
            System.out.println("6. Log a Drainage Node Inspection");
            System.out.println("7. Delete a Simulation Record");
            System.out.println("0. Exit");
            System.out.print("Select an option : ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" :
                    handleRunSimulation(conn, scanner);
                    break;
                case "2" :
                    viewSimulationHistory(conn);
                    break;
                case "3" :
                    listCatchmentBasinsWithLandCover(conn);
                    break;
                case "4" :
                    listDrainageNodes(conn);
                    listNodeInspections(conn);
                    break;
                case "5" :
                    handleAddRainfallEvent(conn, scanner);
                    break;
                case "6" :
                    handleAddNodeInspection(conn, scanner);
                    break;
                case "7" :
                    handleDeleteSimulation(conn, scanner);
                    break;
                case "0" :
                    System.out.println("exiting application. have a nice day!");
                    return;
                default :
                    System.out.println("you entered an invalid option! please enter a number from 0 to 7");
            }
        }
    }

    private static int readIntInput(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("invalid integer input. try again");
            }
        }
    }

    private static double readDoubleInput(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                return Double.parseDouble(line);
            } catch (NumberFormatException e) {
                System.out.println("invalid number input. try again");
            }
        }
    }

    private static void handleRunSimulation(Connection conn, Scanner scanner) throws SQLException {
        listCatchmentBasinsWithLandCover(conn);
        int basinId = readIntInput(scanner, "\nenter basin_id to simulate : ");

        listRainfallEvents(conn);
        int eventId = readIntInput(scanner, "enter event_id to apply : ");

        String basinSql = "SELECT basin_name, area_sqkm, permeability_factor FROM catchment_basin WHERE basin_id = ?";
        String coeffSql = "SELECT SUM((blc.area_percentage / 100.0) * lct.default_runoff_coeff) AS weighted_c " +
                          "FROM basin_land_cover blc " +
                          "JOIN land_cover_type lct ON blc.cover_id = lct.cover_id " +
                          "WHERE blc.basin_id = ?";
        String eventSql = "SELECT event_name, precipitation_mm_per_hr, duration_hr FROM rainfall_event WHERE event_id = ?";

        String basinName;
        double areaSqKm;
        double permeabilityFactor;

        try (PreparedStatement basinStmt = conn.prepareStatement(basinSql)) {
            basinStmt.setInt(1, basinId);
            try (ResultSet rs = basinStmt.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("no catchment basin found with ID " + basinId + ".");
                    return;
                }
                basinName = rs.getString("basin_name");
                areaSqKm = rs.getDouble("area_sqkm");
                permeabilityFactor = rs.getDouble("permeability_factor");
            }
        }

        double runoffCoeff = Math.max(0.05, Math.min(1.0, 1.0 - permeabilityFactor));
        try (PreparedStatement coeffStmt = conn.prepareStatement(coeffSql)) {
            coeffStmt.setInt(1, basinId);
            try (ResultSet rs = coeffStmt.executeQuery()) {
                if (rs.next()) {
                    double weightedC = rs.getDouble("weighted_c");
                    if (!rs.wasNull() && weightedC > 0) {
                        runoffCoeff = weightedC;
                    }
                }
            }
        }

        String eventName;
        double intensityMmPerHr;
        double durationHr;

        try (PreparedStatement eventStmt = conn.prepareStatement(eventSql)) {
            eventStmt.setInt(1, eventId);
            try (ResultSet rs = eventStmt.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("no rainfall event found with ID " + eventId + ".");
                    return;
                }
                eventName = rs.getString("event_name");
                intensityMmPerHr = rs.getDouble("precipitation_mm_per_hr");
                durationHr = rs.getDouble("duration_hr");
            }
        }

        double estimatedRunoff = RunoffCalculator.calculateRunoffVolume(runoffCoeff, intensityMmPerHr, areaSqKm);
        String riskLevel = RunoffCalculator.classifyRiskLevel(estimatedRunoff);

        String insertSql = "INSERT INTO runoff_simulation (basin_id, event_id, estimated_runoff_volume, risk_level) VALUES (?, ?, ?, ?)";
        try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
            insertStmt.setInt(1, basinId);
            insertStmt.setInt(2, eventId);
            insertStmt.setDouble(3, estimatedRunoff);
            insertStmt.setString(4, riskLevel);
            insertStmt.executeUpdate();
        }

        System.out.printf("%nSimulation saved!%nBasin: %s%nEvent: %s (%.2f hr)%nWeighted Runoff Coeff (C): %.3f%nEstimated Runoff (Q): %.3f m^3/s%nRisk Level: %s%n",
                basinName, eventName, durationHr, runoffCoeff, estimatedRunoff, riskLevel);
    }

    private static void viewSimulationHistory(Connection conn) throws SQLException {
        String sql = "SELECT s.simulation_id, b.basin_name, e.event_name, e.precipitation_mm_per_hr, " +
                     "s.estimated_runoff_volume, s.risk_level, s.simulated_at " +
                     "FROM runoff_simulation s " +
                     "JOIN catchment_basin b ON s.basin_id = b.basin_id " +
                     "JOIN rainfall_event e ON s.event_id = e.event_id " +
                     "ORDER BY s.simulation_id DESC";

        System.out.println("\n--- Simulation History ---");
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            boolean hasRows = false;
            while (rs.next()) {
                hasRows = true;
                System.out.printf("Sim #%d | %s | %s (%.1f mm/hr) | Q: %.3f m^3/s | Risk: %s | At: %s%n",
                        rs.getInt("simulation_id"),
                        rs.getString("basin_name"),
                        rs.getString("event_name"),
                        rs.getDouble("precipitation_mm_per_hr"),
                        rs.getDouble("estimated_runoff_volume"),
                        rs.getString("risk_level"),
                        rs.getTimestamp("simulated_at"));
            }
            if (!hasRows) {
                System.out.println("no simulation records found yet.");
            }
        }
    }

    private static void listCatchmentBasinsWithLandCover(Connection conn) throws SQLException {
        String sql = "SELECT b.basin_id, b.basin_name, b.area_sqkm, b.permeability_factor, " +
                     "GROUP_CONCAT(CONCAT(lct.cover_name, ' ', blc.area_percentage, '%') ORDER BY blc.area_percentage DESC SEPARATOR ', ') AS land_cover " +
                     "FROM catchment_basin b " +
                     "LEFT JOIN basin_land_cover blc ON b.basin_id = blc.basin_id " +
                     "LEFT JOIN land_cover_type lct ON blc.cover_id = lct.cover_id " +
                     "GROUP BY b.basin_id, b.basin_name, b.area_sqkm, b.permeability_factor " +
                     "ORDER BY b.basin_id";

        System.out.println("\n--- Catchment Basins & Land Cover ---");
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String cover = rs.getString("land_cover");
                if (cover == null) {
                    cover = "None assigned";
                }
                System.out.printf("%d | %s | Area: %.2f km^2 | Perm: %.2f | Cover: [%s]%n",
                        rs.getInt("basin_id"),
                        rs.getString("basin_name"),
                        rs.getDouble("area_sqkm"),
                        rs.getDouble("permeability_factor"),
                        cover);
            }
        }
    }

    private static void listRainfallEvents(Connection conn) throws SQLException {
        String sql = "SELECT event_id, event_name, precipitation_mm_per_hr, duration_hr FROM rainfall_event ORDER BY event_id";
        System.out.println("\n--- Rainfall Events ---");
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                System.out.printf("%d | %s | Intensity: %.2f mm/hr | Duration: %.2f hr%n",
                        rs.getInt("event_id"),
                        rs.getString("event_name"),
                        rs.getDouble("precipitation_mm_per_hr"),
                        rs.getDouble("duration_hr"));
            }
        }
    }

    private static void listDrainageNodes(Connection conn) throws SQLException {
        String sql = "SELECT d.node_id, d.node_label, b.basin_name, d.elevation_m, d.downstream_node_id " +
                     "FROM drainage_node d " +
                     "JOIN catchment_basin b ON d.basin_id = b.basin_id " +
                     "ORDER BY d.node_id";

        System.out.println("\n--- Drainage Nodes ---");
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                int downstream = rs.getInt("downstream_node_id");
                String downstreamText = rs.wasNull() ? "OUTLET (None)" : "Node #" + downstream;
                System.out.printf("Node #%d (%s) | Basin: %s | Elev: %.2f m | Downstream: %s%n",
                        rs.getInt("node_id"),
                        rs.getString("node_label"),
                        rs.getString("basin_name"),
                        rs.getDouble("elevation_m"),
                        downstreamText);
            }
        }
    }

    private static void listNodeInspections(Connection conn) throws SQLException {
        String sql = "SELECT i.inspection_id, d.node_label, b.basin_name, i.inspected_on, " +
                     "i.water_level_m, i.condition_status, i.remarks " +
                     "FROM node_inspection_log i " +
                     "JOIN drainage_node d ON i.node_id = d.node_id " +
                     "JOIN catchment_basin b ON d.basin_id = b.basin_id " +
                     "ORDER BY i.inspected_on DESC, i.inspection_id DESC";

        System.out.println("\n--- Node Inspection Logs ---");
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                System.out.printf("Insp #%d | %s (%s) | Date: %s | Water: %.2f m | Status: %s | Note: %s%n",
                        rs.getInt("inspection_id"),
                        rs.getString("node_label"),
                        rs.getString("basin_name"),
                        rs.getDate("inspected_on"),
                        rs.getDouble("water_level_m"),
                        rs.getString("condition_status"),
                        rs.getString("remarks"));
            }
        }
    }

    private static void handleAddRainfallEvent(Connection conn, Scanner scanner) throws SQLException {
        System.out.print("\nEnter rainfall event name: ");
        String eventName = scanner.nextLine().trim();
        if (eventName.isEmpty()) {
            System.out.println("Event name cannot be empty.");
            return;
        }

        double intensity = readDoubleInput(scanner, "Enter precipitation intensity (mm/hr): ");
        double duration = readDoubleInput(scanner, "Enter storm duration (hours): ");
        if (intensity <= 0 || duration <= 0) {
            System.out.println("Intensity and duration must be greater than 0.");
            return;
        }

        String sql = "INSERT INTO rainfall_event (event_name, precipitation_mm_per_hr, duration_hr) VALUES (?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, eventName);
            stmt.setDouble(2, intensity);
            stmt.setDouble(3, duration);
            stmt.executeUpdate();
            System.out.println("Rainfall event added successfully!");
        }
    }

    private static void handleAddNodeInspection(Connection conn, Scanner scanner) throws SQLException {
        listDrainageNodes(conn);
        int nodeId = readIntInput(scanner, "\nEnter node_id inspected: ");
        double waterLevel = readDoubleInput(scanner, "Enter measured water level (m): ");

        System.out.print("Enter condition status (NORMAL / WATCH / ALERT): ");
        String status = scanner.nextLine().trim().toUpperCase();
        if (status.isEmpty()) {
            status = "NORMAL";
        }

        System.out.print("Enter remarks: ");
        String remarks = scanner.nextLine().trim();

        String sql = "INSERT INTO node_inspection_log (node_id, inspected_on, water_level_m, condition_status, remarks) " +
                     "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, nodeId);
            stmt.setDate(2, new Date(System.currentTimeMillis()));
            stmt.setDouble(3, waterLevel);
            stmt.setString(4, status);
            stmt.setString(5, remarks);
            stmt.executeUpdate();
            System.out.println("Node inspection logged successfully!");
        } catch (SQLException e) {
            System.out.println("Could not log inspection (verify that node_id exists): " + e.getMessage());
        }
    }

    private static void handleDeleteSimulation(Connection conn, Scanner scanner) throws SQLException {
        viewSimulationHistory(conn);
        int simId = readIntInput(scanner, "\nEnter simulation_id to delete: ");

        String sql = "DELETE FROM runoff_simulation WHERE simulation_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, simId);
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("Simulation #" + simId + " deleted.");
            } else {
                System.out.println("No simulation found with ID #" + simId + ".");
            }
        }
    }
}