CREATE DATABASE IF NOT EXISTS watershed_db;
USE watershed_db;

CREATE TABLE catchment_basin (
    basin_id INT AUTO_INCREMENT PRIMARY KEY,
    basin_name VARCHAR(100) NOT NULL,
    area_sqkm DECIMAL(8, 2) NOT NULL,
    permeability_factor DECIMAL(4, 2) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE drainage_node (
    node_id INT AUTO_INCREMENT PRIMARY KEY,
    basin_id INT NOT NULL,
    node_label VARCHAR(80) NOT NULL,
    elevation_m DECIMAL(7, 2) NOT NULL,
    latitude DECIMAL(10, 8) NOT NULL,
    longitude DECIMAL(11, 8) NOT NULL,
    downstream_node_id INT NULL,
    CONSTRAINT fk_node_basin
        FOREIGN KEY (basin_id) REFERENCES catchment_basin(basin_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_node_downstream
        FOREIGN KEY (downstream_node_id) REFERENCES drainage_node(node_id)
        ON DELETE SET NULL
);

CREATE TABLE rainfall_event (
    event_id INT AUTO_INCREMENT PRIMARY KEY,
    event_name VARCHAR(100) NOT NULL,
    precipitation_mm_per_hr DECIMAL(6, 2) NOT NULL,
    duration_hr DECIMAL(4, 2) NOT NULL DEFAULT 1.00
);

CREATE TABLE runoff_simulation (
    simulation_id INT AUTO_INCREMENT PRIMARY KEY,
    basin_id INT NOT NULL,
    event_id INT NOT NULL,
    estimated_runoff_volume DECIMAL(10, 3) NOT NULL,
    risk_level VARCHAR(20) NOT NULL,
    simulated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sim_basin
        FOREIGN KEY (basin_id) REFERENCES catchment_basin(basin_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_sim_event
        FOREIGN KEY (event_id) REFERENCES rainfall_event(event_id)
        ON DELETE CASCADE
);

CREATE TABLE land_cover_type (
    cover_id INT AUTO_INCREMENT PRIMARY KEY,
    cover_name VARCHAR(60) NOT NULL UNIQUE,
    default_runoff_coeff DECIMAL(4, 2) NOT NULL
);

CREATE TABLE basin_land_cover (
    basin_id INT NOT NULL,
    cover_id INT NOT NULL,
    area_percentage DECIMAL(5, 2) NOT NULL,
    PRIMARY KEY (basin_id, cover_id),
    CONSTRAINT fk_blc_basin
        FOREIGN KEY (basin_id) REFERENCES catchment_basin(basin_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_blc_cover
        FOREIGN KEY (cover_id) REFERENCES land_cover_type(cover_id)
        ON DELETE RESTRICT
);

CREATE TABLE node_inspection_log (
    inspection_id INT AUTO_INCREMENT PRIMARY KEY,
    node_id INT NOT NULL,
    inspected_on DATE NOT NULL,
    water_level_m DECIMAL(5, 2) NOT NULL,
    condition_status VARCHAR(25) NOT NULL,
    remarks VARCHAR(255),
    CONSTRAINT fk_insp_node
        FOREIGN KEY (node_id) REFERENCES drainage_node(node_id)
        ON DELETE CASCADE
);

INSERT INTO catchment_basin (basin_name, area_sqkm, permeability_factor) VALUES
('North Ridge Micro-Catchment', 12.50, 0.45),
('Valley Basin East', 28.00, 0.60),
('Highland Watershed West', 8.20, 0.30);

INSERT INTO drainage_node (basin_id, node_label, elevation_m, latitude, longitude, downstream_node_id) VALUES
(1, 'NR-Upper-01', 215.40, 37.56650000, 126.97800000, NULL),
(1, 'NR-Mid-02', 182.10, 37.56800000, 126.98150000, 1),
(2, 'VB-Out-01', 94.50, 37.55120000, 127.07820000, NULL);

UPDATE drainage_node SET downstream_node_id = 2 WHERE node_id = 1;

INSERT INTO rainfall_event (event_name, precipitation_mm_per_hr, duration_hr) VALUES
('Moderate Spring Shower', 15.00, 2.00),
('Heavy Monsoon Storm', 45.50, 1.50),
('Extreme Flash Flood Event', 80.00, 1.00);

INSERT INTO land_cover_type (cover_name, default_runoff_coeff) VALUES
('Dense Forest', 0.15),
('Grassland / Meadow', 0.30),
('Agricultural Land', 0.45),
('Urban Impervious', 0.85);

INSERT INTO basin_land_cover (basin_id, cover_id, area_percentage) VALUES
(1, 1, 45.00),
(1, 3, 35.00),
(1, 4, 20.00),
(2, 2, 60.00),
(2, 3, 40.00),
(3, 1, 30.00),
(3, 4, 70.00);

INSERT INTO node_inspection_log (node_id, inspected_on, water_level_m, condition_status, remarks) VALUES
(1, '2026-11-10', 0.45, 'NORMAL', 'Clear channel flow'),
(2, '2026-11-12', 1.25, 'WATCH', 'Minor sediment near intake'),
(3, '2026-11-15', 0.80, 'NORMAL', 'Outlet gate operating smoothly');