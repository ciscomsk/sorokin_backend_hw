package ru.sorokin.user;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import ru.sorokin.account.Account;
import ru.sorokin.account.AccountService;
import ru.sorokin.util.TransactionHelper;

import java.util.ArrayList;
import java.util.List;

@Component
public class UserService {
    private final AccountService accountService;
    private final TransactionHelper transactionHelper;

    @Autowired
    public UserService(AccountService accountService, TransactionHelper transactionHelper) {
        this.accountService = accountService;
        this.transactionHelper = transactionHelper;
    }

    public User createUser(String login) {
        String normalizedLogin = validateLogin(login);
        // если нужно свое сообщение об уникальности - нужен отдельный запрос select count(u) where u.login = :login

        return transactionHelper.executeInTransactionOrJoin(session -> {
            User user = new User(normalizedLogin, new ArrayList<>());
            session.persist(user);
            Account defaultAccount = accountService.createAccount(user);
            user.getAccountList().add(defaultAccount);
            return user;
        });
    }

    public List<User> findAll() {
        return transactionHelper.executeInTransactionOrJoin(session ->
                session.createQuery(
                                "select distinct u from User u left join fetch u.accountList",
                                User.class)
                        .getResultList());
    }

    private String validateLogin(String login) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("login must not be blank");
        }

        return login.trim();
    }
}
