CREATE DATABASE IF NOT EXISTS `inspection_db` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `inspection_db`;

CREATE TABLE IF NOT EXISTS `users` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(255) NOT NULL UNIQUE,
    `password` VARCHAR(255) NOT NULL,
    `role` VARCHAR(50) NOT NULL,
    `status` VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS `inspection_items` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `satellite` VARCHAR(255) NOT NULL,
    `category` VARCHAR(255) NOT NULL,
    `name` VARCHAR(255) NOT NULL,
    `sort_order` INT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS `daily_records` (
    `id` VARCHAR(255) PRIMARY KEY,
    `record_date` VARCHAR(50) NOT NULL,
    `satellite` VARCHAR(255) NOT NULL,
    `category` VARCHAR(255) NOT NULL,
    `item_id` BIGINT NOT NULL,
    `item_name` VARCHAR(255) NOT NULL,
    `status_00` VARCHAR(50) DEFAULT 'pending',
    `status_08` VARCHAR(50) DEFAULT 'pending',
    `status_16` VARCHAR(50) DEFAULT 'pending',
    `inspector_00` VARCHAR(255),
    `inspector_08` VARCHAR(255),
    `inspector_16` VARCHAR(255),
    `remarks` TEXT
);
