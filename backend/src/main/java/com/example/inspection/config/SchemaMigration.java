package com.example.inspection.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;

@Component
@Order(0)
public class SchemaMigration implements CommandLineRunner {
    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public SchemaMigration(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) throws Exception {
        addColumnIfMissing("inspection_items", "sort_order", "INT DEFAULT 0");
        addColumnIfMissing("inspection_items", "input_type", "VARCHAR(20) DEFAULT 'select'");
        addColumnIfMissing("inspection_items", "category_sort_order", "INT DEFAULT 0");
       addColumnIfMissing("daily_records", "input_type", "VARCHAR(20) DEFAULT 'select'");
       addColumnIfMissing("users", "name", "VARCHAR(255) DEFAULT ''");
        addIndexIfMissing("inspection_items", "idx_items_satellite_order",
                "CREATE INDEX `idx_items_satellite_order` ON `inspection_items` (`satellite`, `category_sort_order`, `sort_order`)");
        widenStatusColumn("status_00");
        widenStatusColumn("status_08");
        widenStatusColumn("status_16");
    }

    private void addColumnIfMissing(String table, String column, String definition) throws Exception {
        if (!columnExists(table, column)) {
            jdbcTemplate.execute("ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + definition);
        }
    }

    private void widenStatusColumn(String column) throws Exception {
        try (var connection = dataSource.getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();
            try (ResultSet columns = metadata.getColumns(connection.getCatalog(), null, "daily_records", column)) {
                if (columns.next() && columns.getInt("COLUMN_SIZE") < 1000) {
                    jdbcTemplate.execute("ALTER TABLE `daily_records` MODIFY COLUMN `" + column + "` VARCHAR(1000) DEFAULT ''");
                }
            }
        }
    }

    private boolean columnExists(String table, String column) throws Exception {
        try (var connection = dataSource.getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();
            try (ResultSet columns = metadata.getColumns(connection.getCatalog(), null, table, column)) {
                return columns.next();
            }
        }
    }

    private void addIndexIfMissing(String table, String index, String sql) throws Exception {
        try (var connection = dataSource.getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();
            try (ResultSet indexes = metadata.getIndexInfo(connection.getCatalog(), null, table, false, false)) {
                while (indexes.next()) {
                    if (index.equalsIgnoreCase(indexes.getString("INDEX_NAME"))) return;
                }
            }
        }
        jdbcTemplate.execute(sql);
    }
}
