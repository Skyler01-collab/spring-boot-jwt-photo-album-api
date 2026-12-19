package com.example.springDemoWithRest.Service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.springDemoWithRest.Model.Album;
import com.example.springDemoWithRest.Repository.AlbumRepository;

@ExtendWith(MockitoExtension.class)
class AlbumServiceTest {

    @Mock
    private AlbumRepository albumRepository;

    @InjectMocks
    private AlbumService albumService;

    private Album album(long id, String name) {
        Album a = new Album();
        a.setId(id);
        a.setName(name);
        return a;
    }

    @Test
    void save_returnsWhatTheRepositorySaved() {
        Album album = album(1L, "Holiday");
        when(albumRepository.save(album)).thenReturn(album);

        assertThat(albumService.save(album)).isSameAs(album);
        verify(albumRepository).save(album);
    }

    @Test
    void findById_returnsAlbum_whenItExists() {
        when(albumRepository.findById(1L)).thenReturn(Optional.of(album(1L, "Holiday")));

        assertThat(albumService.findById(1L)).isPresent();
    }

    @Test
    void findById_returnsEmpty_whenMissing() {
        when(albumRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(albumService.findById(99L)).isEmpty();
    }

    @Test
    void findByAccount_id_returnsAlbumsOfThatAccount() {
        Album[] albums = { album(1L, "A"), album(2L, "B") };
        when(albumRepository.findByAccount_id(5L)).thenReturn(albums);

        assertThat(albumService.findByAccount_id(5L)).hasSize(2);
    }

    // Passes only after the "Step 0" fix (delete used to throw UnsupportedOperationException).
    @Test
    void delete_delegatesToRepository() {
        Album album = album(1L, "Holiday");

        albumService.delete(album);

        verify(albumRepository).delete(album);
    }
}
