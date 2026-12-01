package ru.sorokin.account;

import org.hibernate.Session;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import ru.sorokin.user.User;
import ru.sorokin.util.TransactionHelper;

import java.util.Comparator;
import java.util.List;

@Component
public class AccountService {
    private final AccountProperties accountProperties;
    private final TransactionHelper transactionHelper;

    @Autowired
    public AccountService(AccountProperties accountProperties, TransactionHelper transactionHelper) {
        this.accountProperties = accountProperties;
        this.transactionHelper = transactionHelper;
    }

    public Account createAccount(User user) {
        if (user == null) {
            throw new IllegalArgumentException("user must not be null");
        }

        return transactionHelper.executeInTransactionOrJoin(session -> {
            Account newAccount = new Account(user, accountProperties.getDefaultAmount());
            session.persist(newAccount);
//            throw new RuntimeException("Test");
            return newAccount;
        });
    }

    public Account createAccountForUser(Integer userId) {
        validatePositiveId(userId, "user id");

        return transactionHelper.executeInTransactionOrJoin(session -> {
            User user = session.find(User.class, userId);
            if (user == null) {
                throw new IllegalArgumentException("No user with id=%s".formatted(userId));
            }

            Account account = new Account(user, accountProperties.getDefaultAmount());
            session.persist(account);
            user.getAccountList().add(account);

            return account;
        });
    }

    public void withdraw(Integer fromAccountId, Integer amount) {
        validatePositiveId(fromAccountId, "account id");
        validatePositiveAmount(amount);

        transactionHelper.executeInTransactionOrJoin(session -> {
            Account account = validateAccount(session, fromAccountId);
            if (amount > account.getMoneyAmount()) {
                throw new IllegalArgumentException(
                        "Insufficient funds on account id=%s, moneyAmount=%s, attempted withdraw=%s"
                                .formatted(account.getId(), account.getMoneyAmount(), amount)
                );
            }
            account.setMoneyAmount(account.getMoneyAmount() - amount);
            return null;
        });
    }

    public void deposit(Integer toAccountId, Integer amount) {
        validatePositiveId(toAccountId, "account id");
        validatePositiveAmount(amount);

        transactionHelper.executeInTransactionOrJoin(session -> {
            Account account = validateAccount(session, toAccountId);
            account.setMoneyAmount(account.getMoneyAmount() + amount);
            return null;
        });
    }

    public void closeAccount(Integer accountId) {
        validatePositiveId(accountId, "account id");

        transactionHelper.executeInTransactionOrJoin(session -> {
            Account accountToClose = session.find(Account.class, accountId);
            if (accountToClose == null) {
                throw new IllegalArgumentException("No account with id=%s".formatted(accountId));
            }

            User owner = accountToClose.getOwner();
            List<Account> userAccounts = session.createQuery(
                            "select a from Account a where a.owner.id = :userId order by a.id",
                            Account.class
                    ).setParameter("userId", owner.getId())
                    .getResultList();

            if (userAccounts.size() == 1) {
                throw new IllegalStateException("Can't close the only one account");
            }

            Account accountToTransfer = userAccounts.stream()
                    .filter(acc -> acc.getId() != accountId)
                    .min(Comparator.comparingInt(Account::getId))
                    .orElseThrow();

            accountToTransfer.setMoneyAmount(
                    Math.addExact(accountToTransfer.getMoneyAmount(), accountToClose.getMoneyAmount())
            );

            owner.getAccountList().remove(accountToClose);
            session.remove(accountToClose);

            return null;
        });
    }

    public void transfer(int fromAccountId, int toAccountId, int amount) {
        validatePositiveId(fromAccountId, "source account id");
        validatePositiveId(toAccountId, "target account id");
        validatePositiveAmount(amount);

        if (fromAccountId == toAccountId) {
            throw new IllegalArgumentException("source and target account id must be different");
        }

        transactionHelper.executeInTransactionOrJoin(session -> {
            Account accountFrom = validateAccount(session, fromAccountId);
            Account accountTo = validateAccount(session, toAccountId);

            if (amount > accountFrom.getMoneyAmount()) {
                throw new IllegalArgumentException(
                        "Insufficient funds on account id=%s, moneyAmount=%s, attempted transfer=%s"
                                .formatted(accountFrom.getId(), accountFrom.getMoneyAmount(), amount)
                );
            }

            int amountToTransfer = accountTo.getOwnerId() == accountFrom.getOwnerId()
                    ? amount
                    : (int) Math.round(amount * (1 - accountProperties.getTransferCommission()));

            int sourceAfter = Math.subtractExact(accountFrom.getMoneyAmount(), amount);
            int targetAfter = Math.addExact(accountTo.getMoneyAmount(), amountToTransfer);
            accountFrom.setMoneyAmount(sourceAfter);
            accountTo.setMoneyAmount(targetAfter);

//            throw new RuntimeException("Test");

            return null;
        });
    }

    private void validatePositiveId(Integer id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(fieldName + " must be > 0");
        }
    }

    private void validatePositiveAmount(Integer amount) {
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("amount must be > 0");
        }
    }

    private Account validateAccount(Session session, Integer id) {
        Account account = session.find(Account.class, id);
        if (account == null) {
            throw new IllegalArgumentException("No account with id=%s".formatted(id));
        }
        return account;
    }
}
