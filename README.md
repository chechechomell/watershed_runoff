<<<<<<< HEAD
# Watershed Runoff Management System using MySQL and Java

A console-based Java application backed by a MySQL database that helps manage small watersheds (catchments) and estimate how much stormwater runoff they produce during rainfall events. It then labels each result with a flood risk level.


## What does it do?

When it rains, some water soaks into the ground and the rest flows over the surface as **runoff**. Too much runoff can overwhelm drainage systems and cause flooding. This project lets you :

- Store information about catchment basins, their land cover, and their drainage networks
- Define rainfall events (light shower to flash flood)
- Simulate how much runoff a basin produces during a given storm
- Classify the result as **LOW**, **MODERATE**, **HIGH**, or **CRITICAL** risk
- Keep a history of simulations and log field inspections of drainage nodes


## How the simulation works

The app uses the **Rational Method**, a standard formula in hydrology:

```
Q = 0.2778 × C × i × A
```

| Symbol | Meaning | Unit |
|--------|---------|------|
| Q | Estimated peak runoff | m³/s |
| C | Runoff coefficient (how much rain becomes runoff) | 0 to 1 |
| i | Rainfall intensity | mm/hr |
| A | Basin area | km² |

**Weighted runoff coefficient (C):** each basin is made up of different land cover types (forest, grassland, farmland, urban surfaces), and each type has its own default coefficient. The app calculates a weighted average based on how much of the basin each type covers. For example, concrete and roads (urban impervious) send far more water downstream than forest does.

If a basin has no land cover data, the app falls back to `C = 1 − permeability_factor`.

**Risk levels** (based on Q):

| Runoff (m³/s) | Risk level |
|---------------|-----------|
| below 15 | LOW |
| 15 to under 50 | MODERATE |
| 50 to under 120 | HIGH |
| 120 and above | CRITICAL |


## Features (main menu)

```
1. Run & Save Runoff Simulation (Weighted Land-Cover Rational Method)
2. View Simulation History & Risk Summary
3. View Basins & Land-Cover Composition
4. View Drainage Network & Node Inspection Logs
5. Add New Rainfall Event
6. Log a Drainage Node Inspection
7. Delete a Simulation Record
0. Exit
```


## Project structure

| File | Purpose |
|------|---------|
| `schema.sql` | Creates the database, all tables, and inserts sample data |
| `DatabaseConnection.java` | Handles the JDBC connection to MySQL |
| `RunoffCalculator.java` | Contains the runoff formula and risk classification logic |
| `Main.java` | The menu-driven console application and all database queries |


## Database design

The database is called `watershed_db` and has 7 tables:

| Table | Description |
|-------|-------------|
| `catchment_basin` | The watersheds: name, area (km²), permeability |
| `drainage_node` | Points in the drainage network (elevation, GPS coordinates). Each node can point to the next node downstream, forming a flow chain |
| `rainfall_event` | Storm definitions: intensity (mm/hr) and duration (hr) |
| `runoff_simulation` | Saved simulation results linking a basin and a rainfall event, with the estimated runoff and risk level |
| `land_cover_type` | Land cover categories with their default runoff coefficient |
| `basin_land_cover` | Links basins to land cover types and the percentage of the basin each covers (many-to-many) |
| `node_inspection_log` | Field inspection records for drainage nodes (water level, condition, remarks) |

**Relationships in short:**

- One basin has many drainage nodes, simulations, and land cover entries
- `drainage_node.downstream_node_id` refers back to the same table (a self-reference) to model water flowing from node to node
- Deleting a basin cascades to its nodes, simulations, and land cover rows; a land cover type that is still in use cannot be deleted (`ON DELETE RESTRICT`)


## Getting started

### Requirements

- Java JDK 8 or newer
- MySQL Server 8.x (or compatible)
- [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/) (the JDBC driver `.jar` file)

### 1. Set up the database

Run the schema file in MySQL:

```bash
mysql -u root -p < schema.sql
```

This creates `watershed_db` and fills it with sample basins, nodes, rainfall events, land cover data, and inspection logs.

### 2. Configure the connection

Open `DatabaseConnection.java` and set your own MySQL username and password.

### 3. Compile and run

Place the Connector/J jar in the project folder, then:

```bash
#compile
javac -cp ".:mysql-connector-j-x.x.x.jar" *.java

#run (Linux / macOS)
java -cp ".:mysql-connector-j-x.x.x.jar" Main

#run (Windows uses ; instead of :)
java -cp ".;mysql-connector-j-x.x.x.jar" Main
```

Replace `x.x.x` with your jar's version. To test only the database connection, run `DatabaseConnection` instead of `Main`.


## Technologies used

- **Java** (JDBC, `PreparedStatement` for safe SQL queries)
- **MySQL** (relational design with foreign keys, joins, aggregation with `SUM` and `GROUP_CONCAT`)


## Possible future improvements

- Use the storm duration in the calculation (currently only intensity is used)
- Add a GUI or web front end
- Add options to edit or add basins, nodes, and land cover from the app
- Read database credentials from environment variables or a config file


## Author

Made by Che Adam Haris Bin Che Mohd Sukri 체 아담 하리스 빈 체 모하마드 슈크리 as a database course project!
