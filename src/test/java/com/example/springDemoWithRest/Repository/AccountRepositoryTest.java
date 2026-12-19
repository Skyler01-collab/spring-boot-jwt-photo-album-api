package com.example.springDemoWithRest.Repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import com.example.springDemoWithRest.Model.Account;

@DataJpaTest
class AccountRepositoryTest {

    @Autowired
    private AccountRepository accountRepository;

    private Account account(String email) {
        Account a = new Account();
        a.setEmail(email);
        a.setPassword("hash");
        a.setAuthorities("USER");
        return a;
    }

    @Test
    void findByEmail_returnsTheSavedAccount() {
        accountRepository.save(account("becca@example.com"));

        assertThat(accountRepository.findByEmail("becca@example.com"))
                .isPresent()
                .get()
                .extracting(Account::getAuthorities)
                .isEqualTo("USER");
    }

    @Test
    void findByEmail_returnsEmpty_forUnknownEmail() {
        assertThat(accountRepository.findByEmail("nobody@example.com")).isEmpty();
    }

    @Test
    void savingTwoAccountsWithTheSameEmail_violatesUniqueConstraint() {
        accountRepository.saveAndFlush(account("dup@example.com"));

        assertThatThrownBy(() -> accountRepository.saveAndFlush(account("dup@example.com")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
