package ru.sorokin.util;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.resource.transaction.spi.TransactionStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

@Component
public class TransactionHelper {
    private final SessionFactory sessionFactory;

    @Autowired
    public TransactionHelper(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public <T> T executeInTransactionOrJoin(Function<Session, T> action) {
        Objects.requireNonNull(action, "action must not be null");

        Session session = sessionFactory.getCurrentSession();
        Transaction tx = session.getTransaction();
        TransactionStatus status = tx.getStatus();

        if (status != TransactionStatus.NOT_ACTIVE) {
            if (status != TransactionStatus.ACTIVE) {
                throw new IllegalStateException("Cannot join transaction: status=" + status);
            }
            return action.apply(session);
        }

        Transaction newTx = session.beginTransaction();
        try {
            T result = action.apply(session);
            newTx.commit();
            if (newTx.getStatus() != TransactionStatus.COMMITTED) {
                throw new IllegalStateException("Transaction was not committed, status=" + newTx.getStatus());
            }
            return result;
        } catch (RuntimeException | Error e) {
            rollbackQuietly(newTx, e);
            throw e;
        }
    }

    public <T> T executeInTransactionOrJoin(Supplier<T> action) {
        Objects.requireNonNull(action, "action must not be null");
        return executeInTransactionOrJoin(session -> action.get());
    }

    private static void rollbackQuietly(Transaction tx, Throwable cause) {
        if (tx.getStatus().canRollback()) {
            try {
                tx.rollback();
            } catch (RuntimeException rollbackEx) {
                cause.addSuppressed(rollbackEx);
            }
        }
    }

    private <T> T executeInTransactionOrJoinInitial(Supplier<T> action) {
        Session session = sessionFactory.getCurrentSession();
        Transaction tx = session.getTransaction();
        boolean owner = tx.getStatus() == TransactionStatus.NOT_ACTIVE;

        if (owner) {
            tx = session.beginTransaction();
        }

        try {
            T result = action.get();
            if (owner) {
                tx.commit();
            }
            return result;
        } catch (RuntimeException e) {
            if (owner) {
                tx.rollback();
            }
            throw e;
        } finally {
            if (owner) {
                session.close();
            }
        }
    }
}
