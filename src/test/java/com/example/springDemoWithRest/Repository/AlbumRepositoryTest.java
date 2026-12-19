package com.example.springDemoWithRest.Repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import com.example.springDemoWithRest.Model.Account;
import com.example.springDemoWithRest.Model.Album;

@DataJpaTest
class AlbumRepositoryTest {

    @Autowired
    private AlbumRepository albumRepository;

    @Autowired
    private AccountRepository accountRepository;

    private Account saveAccount(String email) {
        Account a = new Account();
        a.setEmail(email);
        a.setPassword("hash");
        a.setAuthorities("USER");
        return accountRepository.save(a);
    }

    private Album saveAlbum(String name, Account owner) {
        Album album = new Album();
        album.setName(name);
        album.setDescription("desc");
        album.setAccount(owner);
        return albumRepository.save(album);
    }

    @Test
    void save_assignsAnId() {
        Album saved = saveAlbum("Holiday", saveAccount("a@example.com"));

        assertThat(saved.getId()).isPositive();
        assertThat(albumRepository.findById(saved.getId())).isPresent();
    }

    @Test
    void findByAccount_id_returnsOnlyThatAccountsAlbums() {
        Account becca = saveAccount("becca@example.com");
        Account other = saveAccount("other@example.com");
        saveAlbum("Beach", becca);
        saveAlbum("Mountains", becca);
        saveAlbum("Not mine", other);

        Album[] result = albumRepository.findByAccount_id(becca.getId());

        assertThat(result).hasSize(2);
        assertThat(result).extracting(Album::getName).containsExactlyInAnyOrder("Beach", "Mountains");
    }

    @Test
    void findByAccount_id_returnsEmpty_whenAccountHasNoAlbums() {
        Account lonely = saveAccount("lonely@example.com");

        assertThat(albumRepository.findByAccount_id(lonely.getId())).isEmpty();
    }

    @Test
    void delete_removesTheAlbum() {
        Album saved = saveAlbum("Temp", saveAccount("t@example.com"));

        albumRepository.delete(saved);

        assertThat(albumRepository.findById(saved.getId())).isEmpty();
    }
}
