package com.example.springDemoWithRest.Service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.springDemoWithRest.Model.Photo;
import com.example.springDemoWithRest.Repository.PhotoRepository;

@ExtendWith(MockitoExtension.class)
class PhotoServiceTest {

    @Mock
    private PhotoRepository photoRepository;

    @InjectMocks
    private PhotoService photoService;

    private Photo photo(long id, String name) {
        Photo p = new Photo();
        p.setId(id);
        p.setName(name);
        return p;
    }

    @Test
    void save_delegatesToRepository() {
        Photo photo = photo(1L, "Beach");
        when(photoRepository.save(photo)).thenReturn(photo);

        assertThat(photoService.save(photo)).isSameAs(photo);
    }

    @Test
    void findById_returnsPhoto() {
        when(photoRepository.findById(1L)).thenReturn(Optional.of(photo(1L, "Beach")));

        assertThat(photoService.findById(1L)).isPresent();
    }

    @Test
    void findByAlbum_id_returnsPhotosOfThatAlbum() {
        when(photoRepository.findByAlbum_id(7L)).thenReturn(List.of(photo(1L, "A"), photo(2L, "B")));

        assertThat(photoService.findByAlbum_id(7L)).hasSize(2);
    }

    // Passes only after the "Step 0" fix.
    @Test
    void delete_delegatesToRepository() {
        Photo photo = photo(1L, "Beach");

        photoService.delete(photo);

        verify(photoRepository).delete(photo);
    }
}
