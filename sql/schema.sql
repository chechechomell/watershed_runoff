CREATE DATABASE IF NOT EXISTS watershed_db;
USE watershed_db;

CREATE TABLE catchment_basin (
    basin_id INT AUTO_INCREMENT PRIMARY KEY,
    basin_name VARCHAR(100) NOT NULL,
    area_sqkm FLOAT NOT NULL,
    permeability_factor FLOAT NOT NULL
);

CREATE TABLE drainage_node (
    node_id INT AUTO_INCREMENT PRIMARY KEY,
    basin_id INT NOT NULL,
    elevation_m FLOAT NOT NULL,
    latitude DECIMAL(10, 8) NOT NULL,
    longitude DECIMAL(11, 8) NOT NULL,
    downstream_node_id INT NULL,
    FOREIGN KEY (basin_id) REFERENCES catchment_basin(basin_id) ON DELETE CASCADE,
    FOREIGN KEY (downstream_node_id) REFERENCES drainage_node(node_id) ON DELETE SET NULL
);

CREATE TABLE rainfall_event (
    event_id INT AUTO_INCREMENT PRIMARY KEY,
    event_name VARCHAR(100) NOT NULL,
    precipitation_mm_per_hr FLOAT NOT NULL,
    recorded_date DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE runoff_simulation (
    simulation_id INT AUTO_INCREMENT PRIMARY KEY,
    basin_id INT NOT NULL,
    event_id INT NOT NULL,
    estimated_runoff_volume FLOAT NOT NULL,
    risk_level VARCHAR(50) NOT NULL,
    simulated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (basin_id) REFERENCES catchment_basin(basin_id) ON DELETE CASCADE,
    FOREIGN KEY (event_id) REFERENCES rainfall_event(event_id) ON DELETE CASCADE
);

INSERT INTO catchment_basin (basin_name, area_sqkm, permeability_factor) VALUES
('North Ridge Micro-Catchment', 12.5, 0.45),
('Valley Basin East', 28.0, 0.60),
('Highland Watershed West', 8.2, 0.30);

INSERT INTO drainage_node (basin_id, elevation_m, latitude, longitude, downstream_node_id) VALUES
(1, 215.0, 37.56650000, 126.97800000, NULL),
(1, 240.5, 37.56800000, 126.97950000, 1),
(2, 142.0, 37.55120000, 127.07820000, NULL);

INSERT INTO rainfall_event (event_name, precipitation_mm_per_hr) VALUES
('Moderate Spring Shower', 15.0),
('Heavy Monsoon Storm', 45.5),
('Extreme Flash Flood Event', 80.0);