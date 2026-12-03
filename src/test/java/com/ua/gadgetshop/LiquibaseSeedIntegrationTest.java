package com.ua.gadgetshop;

import static org.assertj.core.api.Assertions.assertThat;

import com.ua.gadgetshop.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Перевіряє, що на чистій базі Liquibase створює схему, view, функцію, FTS-індекс і заповнює search_vector. */
class LiquibaseSeedIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void schemaObjectsExist() {
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.views WHERE table_name = 'gadgets_discounted'",
                Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM pg_proc WHERE proname = 'count_gadgets_by_brand'",
                Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM databasechangelog", Integer.class)).isEqualTo(6);
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM pg_indexes WHERE indexname = 'idx_gadgets_search_vector'",
                Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM gadgets WHERE search_vector IS NULL", Integer.class)).isZero();
    }
}
