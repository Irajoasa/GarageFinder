-- GarageFinder database schema
-- Run this on XAMPP MySQL (e.g. via phpMyAdmin or `mysql -u root`)

CREATE DATABASE IF NOT EXISTS garagefinder
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE garagefinder;

CREATE TABLE IF NOT EXISTS users (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    email      VARCHAR(150) NOT NULL UNIQUE,
    password   TEXT NOT NULL,
    full_name  VARCHAR(150) NOT NULL,
    phone      VARCHAR(30)  NOT NULL,
    role       VARCHAR(20)  NOT NULL DEFAULT 'customer',
    created_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS storage_locations (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(150) NOT NULL,
    address         TEXT         NOT NULL,
    total_slots     INT          NOT NULL DEFAULT 0,
    available_slots INT          NOT NULL DEFAULT 0,
    price_per_day   DOUBLE       NOT NULL DEFAULT 0,
    description     TEXT,
    image_uri       TEXT,
    created_at      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bookings (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    user_id        INT    NOT NULL,
    location_id    INT    NOT NULL,
    start_date     BIGINT NOT NULL,
    end_date       BIGINT NOT NULL,
    vehicle_plate  VARCHAR(30) NOT NULL,
    vehicle_type   VARCHAR(50) NOT NULL,
    total_price    DOUBLE NOT NULL DEFAULT 0,
    status         VARCHAR(20) NOT NULL DEFAULT 'pending',
    created_at     TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bookings_user     FOREIGN KEY (user_id)     REFERENCES users(id)             ON DELETE CASCADE,
    CONSTRAINT fk_bookings_location FOREIGN KEY (location_id) REFERENCES storage_locations(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- To promote a user to admin manually:
--   UPDATE users SET role = 'admin' WHERE email = 'admin@example.com';
