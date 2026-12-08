package org.example.repository;

import org.example.util.AccountStatus;
import org.example.util.AccountType;

import java.util.List;

public interface BankAccountRepository<ID, T> extends Repository<ID, T> {
    List<T> getByAccountType(AccountType accountType);

    List<T> getByUserId(ID userId);

    List<T> getByStatus(AccountStatus status);

    ID getPersonIdByAccountId(ID accountId);
}
