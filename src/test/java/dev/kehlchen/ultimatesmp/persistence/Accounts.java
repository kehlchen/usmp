package dev.kehlchen.ultimatesmp.persistence;

import dev.kehlchen.ultimatesmp.persistence.api.Transaction;
import dev.kehlchen.ultimatesmp.persistence.migration.CoreMigrations;
import dev.kehlchen.ultimatesmp.persistence.migration.Migration;
import dev.kehlchen.ultimatesmp.persistence.repository.SqlRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Test-only repository and schema. Shows how a gameplay module would use the infrastructure. */
final class Accounts extends SqlRepository {

    /** Released migrations plus test tables for balances and idempotent deposits. */
    static List<Migration> migrations() {
        String accounts = "CREATE TABLE test_accounts (id VARCHAR(36) PRIMARY KEY, balance BIGINT NOT NULL)";
        // Table-level FOREIGN KEY: MySQL ignores the inline column form.
        String deposits = "CREATE TABLE test_deposits (request_id VARCHAR(36) PRIMARY KEY, "
                + "account VARCHAR(36) NOT NULL, amount BIGINT NOT NULL, "
                + "FOREIGN KEY (account) REFERENCES test_accounts (id))";
        List<Migration> all = new ArrayList<>(CoreMigrations.all());
        all.add(new Migration(2, "test accounts", List.of(accounts, deposits),
                List.of(accounts + " ENGINE=InnoDB", deposits + " ENGINE=InnoDB")));
        return all;
    }

    void create(Transaction tx, UUID id, long balance) {
        update(tx, "INSERT INTO test_accounts (id, balance) VALUES (?, ?)", id, balance);
    }

    long balance(Transaction tx, UUID id) {
        return queryOne(tx, row -> row.getLong(1), "SELECT balance FROM test_accounts WHERE id = ?", id)
                .orElse(-1L);
    }

    /** Deposit once per request id; read-modify-write with a row lock where the backend needs one. */
    void deposit(Transaction tx, UUID request, UUID account, long amount) {
        long current = queryOne(tx, row -> row.getLong(1),
                "SELECT balance FROM test_accounts WHERE id = ?" + dialect(tx).forUpdate(), account)
                .orElse(0L);
        update(tx, "UPDATE test_accounts SET balance = ? WHERE id = ?", current + amount, account);
        update(tx, "INSERT INTO test_deposits (request_id, account, amount) VALUES (?, ?, ?)",
                request, account, amount);
    }

    void rawDeposit(Transaction tx, UUID account) {
        update(tx, "INSERT INTO test_deposits (request_id, account, amount) VALUES (?, ?, 1)",
                UUID.randomUUID(), account);
    }

    List<Integer> appliedVersions(Transaction tx) {
        return queryList(tx, row -> row.getInt(1),
                "SELECT version FROM usmp_schema_history WHERE success = 1 ORDER BY version");
    }

    int execute(Transaction tx, String sql, Object... parameters) {
        return update(tx, sql, parameters);
    }

    String single(Transaction tx, String sql) {
        return queryOne(tx, row -> row.getString(1), sql).orElse(null);
    }
}
