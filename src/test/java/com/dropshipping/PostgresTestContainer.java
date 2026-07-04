package com.dropshipping;

import org.testcontainers.containers.PostgreSQLContainer;

public final class PostgresTestContainer {

    public static final PostgreSQLContainer<?> INSTANCE =
            new PostgreSQLContainer<>("postgres:16")
                    .withDatabaseName("dropshipping")
                    .withUsername("dropshipping")
                    .withPassword("dropshipping");

    static {
        INSTANCE.start();
    }

    private PostgresTestContainer() {}
}
