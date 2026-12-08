CREATE TABLE IF NOT EXISTS `users` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
   `username` VARCHAR(255) NOT NULL UNIQUE,
   `name` VARCHAR(255) DEFAULT '',
   `password` VARCHAR(255) NOT NULL,
    `role` VARCHAR(50) NOT NULL,
    `status` VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS `inspection_items` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `satellite` VARCHAR(255) NOT NULL,
    `category` VARCHAR(255) NOT NULL,
    `name` VARCHAR(255) NOT NULL,
    `sort_order` INT DEFAULT 0,
    `input_type` VARCHAR(20) DEFAULT 'select',
    `category_sort_order` INT DEFAULT 0,
    KEY `idx_items_satellite_order` (`satellite`, `category_sort_order`, `sort_order`)
);

CREATE TABLE IF NOT EXISTS `daily_records` (
    `id` VARCHAR(255) PRIMARY KEY,
    `record_date` VARCHAR(50) NOT NULL,
    `satellite` VARCHAR(255) NOT NULL,
    `category` VARCHAR(255) NOT NULL,
    `item_id` BIGINT NOT NULL,
    `item_name` VARCHAR(255) NOT NULL,
    `status_00` VARCHAR(1000) DEFAULT '',
    `status_08` VARCHAR(1000) DEFAULT '',
    `status_16` VARCHAR(1000) DEFAULT '',
    `inspector_00` VARCHAR(255),
    `inspector_08` VARCHAR(255),
    `inspector_16` VARCHAR(255),
    `remarks` TEXT,
    `input_type` VARCHAR(20) DEFAULT 'select',
    UNIQUE KEY `uk_date_item` (`record_date`, `item_id`)
);

CREATE TABLE IF NOT EXISTS `blog_posts` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `title` VARCHAR(200) NOT NULL,
    `summary` VARCHAR(500) DEFAULT '',
    `content` TEXT NOT NULL,
    `cover_image` VARCHAR(500),
    `author` VARCHAR(255) NOT NULL,
    `published_at` DATETIME NOT NULL,
    KEY `idx_blog_published_at` (`published_at`)
);

CREATE TABLE IF NOT EXISTS `archived_daily_records` (
    `id` VARCHAR(255) PRIMARY KEY,
    `record_date` VARCHAR(50) NOT NULL,
    `satellite` VARCHAR(255) NOT NULL,
    `category` VARCHAR(255) NOT NULL,
    `item_id` BIGINT NOT NULL,
    `item_name` VARCHAR(255) NOT NULL,
    `status_00` VARCHAR(1000) DEFAULT '',
    `status_08` VARCHAR(1000) DEFAULT '',
    `status_16` VARCHAR(1000) DEFAULT '',
    `inspector_00` VARCHAR(255),
    `inspector_08` VARCHAR(255),
    `inspector_16` VARCHAR(255),
    `remarks` TEXT,
    `input_type` VARCHAR(20) DEFAULT 'select',
    KEY `idx_archive_date` (`record_date`)
);
