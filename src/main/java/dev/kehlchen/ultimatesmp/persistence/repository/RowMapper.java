package dev.kehlchen.ultimatesmp.persistence.repository;

import java.sql.ResultSet;
import java.sql.SQLException;

/** Maps the current row to an immutable value. */
@FunctionalInterface
public interface RowMapper<T> {
    T map(ResultSet row) throws SQLException;
}
