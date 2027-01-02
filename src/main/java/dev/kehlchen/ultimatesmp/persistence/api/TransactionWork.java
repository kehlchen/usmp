package dev.kehlchen.ultimatesmp.persistence.api;

/** Code executed inside one transaction. Throwing anything rolls the transaction back. */
@FunctionalInterface
public interface TransactionWork<T> {
    T execute(Transaction transaction) throws Exception;
}
