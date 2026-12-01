import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        try (Connection conn = DatabaseConnection.getConnection();
             Scanner scanner = new Scanner(System.in)) {

            if (conn == null) {
                System.out.println("Database connection is null. Aborting simulation.");
                return;
            }

            listCatchmentBasins(conn);
            System.out.print("\nEnter basin_id to simulate: ");
            int basinId = Integer.parseInt(scanner.nextLine().trim());

            listRainfallEvents(conn);
            System.out.print("\nEnter event_id to apply: ");
            int eventId = Integer.parseInt(scanner.nextLine().trim());

            runAndSaveSimulation(conn, basinId, eventId);

        } catch (SQLException e) {
            System.out.println("SQL Error: " + e.getMessage());
            e.printStackTrace();
        } catch (NumberFormatException e) {
            System.out.println("Please enter valid numeric IDs.");
        }
    }

    private static void listCatchmentBasins(Connection conn) throws SQLException {
        String sql = "SELECT basin_id, basin_name, area_sqkm, permeability_factor FROM catchment_basin ORDER BY basin_id";
        System.out.println("\n--- Catchment Basins ---");
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                System.out.printf("%d | %s | Area: %.2f km^2 | Permeability: %.2f%n",
                        rs.getInt("basin_id"),
                        rs.getString("basin_name"),
                        rs.getFloat("area_sqkm"),
                        rs.getFloat("permeability_factor"));
            }
        }
    }

    private static void listRainfallEvents(Connection conn) throws SQLException {
        String sql = "SELECT event_id, event_name, precipitation_mm_per_hr FROM rainfall_event ORDER BY event_id";
        System.out.println("\n--- Rainfall Events ---");
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                System.out.printf("%d | %s | Intensity: %.2f mm/hr%n",
                        rs.getInt("event_id"),
                        rs.getString("event_name"),
                        rs.getFloat("precipitation_mm_per_hr"));
            }
        }
    }

    private static void runAndSaveSimulation(Connection conn, int basinId, int eventId) throws SQLException {
        String basinSql = "SELECT basin_name, area_sqkm, permeability_factor FROM catchment_basin WHERE basin_id = ?";
        String eventSql = "SELECT event_name, precipitation_mm_per_hr FROM rainfall_event WHERE event_id = ?";

        String basinName;
        double areaSqKm;
        double permeabilityFactor;

        try (PreparedStatement basinStmt = conn.prepareStatement(basinSql)) {
            basinStmt.setInt(1, basinId);
            try (ResultSet rs = basinStmt.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("No catchment basin found with ID " + basinId);
                    return;
                }
                basinName = rs.getString("basin_name");
                areaSqKm = rs.getFloat("area_sqkm");
                permeabilityFactor = rs.getFloat("permeability_factor");
            }
        }

        String eventName;
        double intensityMmPerHr;

        try (PreparedStatement eventStmt = conn.prepareStatement(eventSql)) {
            eventStmt.setInt(1, eventId);
            try (ResultSet rs = eventStmt.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("No rainfall event found with ID " + eventId);
                    return;
                }
                eventName = rs.getString("event_name");
                intensityMmPerHr = rs.getFloat("precipitation_mm_per_hr");
            }
        }

        double runoffCoeff = Math.max(0.05, Math.min(1.0, 1.0 - permeabilityFactor));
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

        System.out.printf("%nSimulation saved!%nBasin: %s%nEvent: %s%nEstimated Runoff (Q): %.3f m^3/s%nRisk Level: %s%n",
                basinName, eventName, estimatedRunoff, riskLevel);
    }
}