package com.example.springDemoWithRest.Service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.springDemoWithRest.Model.Account;
import com.example.springDemoWithRest.Repository.AccountRepository;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AccountService accountService;

    private Account newAccount(String email, String rawPassword, String authorities) {
        Account a = new Account();
        a.setEmail(email);
        a.setPassword(rawPassword);
        a.setAuthorities(authorities);
        return a;
    }

    @Test
    void save_encodesThePassword() {
        Account account = newAccount("becca@example.com", "plain-pass", "USER");
        when(passwordEncoder.encode("plain-pass")).thenReturn("ENCODED");
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account saved = accountService.save(account);

        assertThat(saved.getPassword()).isEqualTo("ENCODED");
    }

    @Test
    void save_defaultsAuthorityToUser_whenNoneGiven() {
        Account account = newAccount("becca@example.com", "plain-pass", null);
        when(passwordEncoder.encode("plain-pass")).thenReturn("ENCODED");
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account saved = accountService.save(account);

        assertThat(saved.getAuthorities()).isEqualTo("USER");
    }

    @Test
    void save_keepsAuthorities_whenProvided() {
        Account account = newAccount("admin@example.com", "plain-pass", "ADMIN USER");
        when(passwordEncoder.encode("plain-pass")).thenReturn("ENCODED");
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account saved = accountService.save(account);

        assertThat(saved.getAuthorities()).isEqualTo("ADMIN USER");
    }

    @Test
    void findByEmail_delegatesToRepository() {
        Account account = newAccount("becca@example.com", "x", "USER");
        when(accountRepository.findByEmail("becca@example.com")).thenReturn(Optional.of(account));

        assertThat(accountService.findByEmail("becca@example.com")).contains(account);
    }

    @Test
    void findAll_returnsEverythingFromRepository() {
        List<Account> accounts = List.of(newAccount("a@x.com", "p", "USER"), newAccount("b@x.com", "p", "USER"));
        when(accountRepository.findAll()).thenReturn(accounts);

        assertThat(accountService.findAll()).hasSize(2);
    }

    @Test
    void loadUserByUsername_returnsUserDetails_whenAccountExists() {
        Account account = newAccount("becca@example.com", "HASH", "USER");
        when(accountRepository.findByEmail("becca@example.com")).thenReturn(Optional.of(account));

        UserDetails details = accountService.loadUserByUsername("becca@example.com");

        assertThat(details.getUsername()).isEqualTo("becca@example.com");
        assertThat(details.getPassword()).isEqualTo("HASH");
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("USER");
    }

    @Test
    void loadUserByUsername_throws_whenAccountMissing() {
        when(accountRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.loadUserByUsername("ghost@example.com"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("ghost@example.com");
    }

    // These two cover the TODO methods that used to throw UnsupportedOperationException.
    // They only pass after you apply the "Step 0" fixes.
    @Test
    void findById_delegatesToRepository() {
        Account account = newAccount("becca@example.com", "x", "USER");
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        assertThat(accountService.findById(1L)).contains(account);
    }

    @Test
    void deleteByID_delegatesToRepository() {
        accountService.deleteByID(1L);

        verify(accountRepository).deleteById(1L);
    }
}
