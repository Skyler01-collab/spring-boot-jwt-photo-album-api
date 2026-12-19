package com.example.springDemoWithRest.Repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import com.example.springDemoWithRest.Model.Account;
import com.example.springDemoWithRest.Model.Album;
import com.example.springDemoWithRest.Model.Photo;

@DataJpaTest
class PhotoRepositoryTest {

    @Autowired
    private PhotoRepository photoRepository;

    @Autowired
    private AlbumRepository albumRepository;

    @Autowired
    private AccountRepository accountRepository;

    private Album saveAlbum(String name) {
        Account account = new Account();
        account.setEmail(name + "@example.com");
        account.setPassword("hash");
        account.setAuthorities("USER");
        account = accountRepository.save(account);

        Album album = new Album();
        album.setName(name);
        album.setDescription("desc");
        album.setAccount(account);
        return albumRepository.save(album);
    }

    private Photo savePhoto(String name, Album album) {
        Photo photo = new Photo();
        photo.setName(name);
        photo.setDescription("desc");
        photo.setOriginalFileName(name + ".jpg");
        photo.setFileName("abc123" + name + ".jpg");
        photo.setAlbum(album);
        return photoRepository.save(photo);
    }

    @Test
    void findByAlbum_id_returnsOnlyPhotosOfThatAlbum() {
        Album holiday = saveAlbum("holiday");
        Album work = saveAlbum("work");
        savePhoto("beach", holiday);
        savePhoto("sunset", holiday);
        savePhoto("desk", work);

        assertThat(photoRepository.findByAlbum_id(holiday.getId()))
                .extracting(Photo::getName)
                .containsExactlyInAnyOrder("beach", "sunset");
    }

    @Test
    void findByAlbum_id_returnsEmptyList_forAlbumWithoutPhotos() {
        Album empty = saveAlbum("empty");

        assertThat(photoRepository.findByAlbum_id(empty.getId())).isEmpty();
    }
}
