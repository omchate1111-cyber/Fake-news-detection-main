-- Run on MySQL 8. Creates the database if it does not already exist.
-- Never drops your existing users or records. For existing databases back up first.
CREATE DATABASE IF NOT EXISTS healthai CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE healthai;
CREATE TABLE IF NOT EXISTS users (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(255) NOT NULL, email VARCHAR(255) NOT NULL UNIQUE,
 password VARCHAR(255) NOT NULL, phone VARCHAR(255) NOT NULL, age INT, blood_group VARCHAR(255),
 allergies VARCHAR(255), conditions VARCHAR(255), created_at DATETIME(6),
 date_of_birth DATE, emergency_contact_name VARCHAR(255), emergency_contact_phone VARCHAR(255)
);
CREATE TABLE IF NOT EXISTS medical_records (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, created_at DATETIME(6) NOT NULL,
 title VARCHAR(160) NOT NULL, category VARCHAR(40) NOT NULL, file_name VARCHAR(255), content_type VARCHAR(255),
 size BIGINT NOT NULL, content LONGBLOB, INDEX (user_id), FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS medicine_reminders (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,user_id BIGINT NOT NULL,created_at DATETIME(6) NOT NULL,
 name VARCHAR(120) NOT NULL,dosage VARCHAR(255),instructions VARCHAR(255),start_date DATE,end_date DATE,
 scheduled_time TIME,active BIT NOT NULL,INDEX (user_id),FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS medicine_logs (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,user_id BIGINT NOT NULL,created_at DATETIME(6) NOT NULL,
 reminder_id BIGINT NOT NULL,dose_date DATE NOT NULL,status VARCHAR(255),UNIQUE(reminder_id,dose_date),
 INDEX (user_id),FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS appointments (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,user_id BIGINT NOT NULL,created_at DATETIME(6) NOT NULL,
 doctor_id BIGINT,doctor_name VARCHAR(255),scheduled_at DATETIME(6),reason VARCHAR(255),status VARCHAR(255),
 provider_booking BIT, test_provider BIT, slot_key VARCHAR(255) UNIQUE,INDEX (user_id),FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS symptom_checks (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,user_id BIGINT NOT NULL,created_at DATETIME(6) NOT NULL,
 symptoms VARCHAR(2000),duration VARCHAR(255),severity VARCHAR(255),guidance VARCHAR(4000),mode VARCHAR(255),
 INDEX (user_id),FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS health_metrics (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,user_id BIGINT NOT NULL,created_at DATETIME(6) NOT NULL,
 metric_type VARCHAR(255),metric_value DOUBLE NOT NULL,unit VARCHAR(255),measured_at DATETIME(6),source VARCHAR(255),device_name VARCHAR(100),
 INDEX (user_id),FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS wearable_devices (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,user_id BIGINT NOT NULL,created_at DATETIME(6) NOT NULL,
 name VARCHAR(255),provider VARCHAR(255),status VARCHAR(255),INDEX (user_id),FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS notifications (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,user_id BIGINT NOT NULL,created_at DATETIME(6) NOT NULL,
 type VARCHAR(255),message VARCHAR(255),read_status BIT NOT NULL,INDEX (user_id),FOREIGN KEY (user_id) REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS emergency_events (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,user_id BIGINT NOT NULL,created_at DATETIME(6) NOT NULL,
 latitude DOUBLE,longitude DOUBLE,status VARCHAR(255),purpose VARCHAR(30),INDEX (user_id),FOREIGN KEY (user_id) REFERENCES users(id)
);
-- Existing users table: Hibernate ddl-auto=update adds missing profile columns.
CREATE TABLE IF NOT EXISTS doctor_profiles (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL UNIQUE,
 display_name VARCHAR(120) NOT NULL, specialization VARCHAR(120) NOT NULL,
 hospital VARCHAR(150) NOT NULL, active BIT NOT NULL, test_account BIT NOT NULL,
 FOREIGN KEY (user_id) REFERENCES users(id)
);
-- Test provider provisioning is explicit (create-test-provider.sql). No fabricated hospital rows.
-- For an existing database use Hibernate update after backup; CREATE IF NOT EXISTS does not add missing columns.
