package com.example.springDemoWithRest.Controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.example.springDemoWithRest.Model.Account;
import com.example.springDemoWithRest.Model.Album;
import com.example.springDemoWithRest.Model.Photo;
import com.example.springDemoWithRest.Security.SecurityConfig;
import com.example.springDemoWithRest.Service.AccountService;
import com.example.springDemoWithRest.Service.AlbumService;
import com.example.springDemoWithRest.Service.PhotoService;

@WebMvcTest(AlbumController.class)
@Import(SecurityConfig.class)
class AlbumControllerTest {

    private static final String SKYLER = "skyler@gmail.com";
    private static final String JULIAN = "julian@gmail.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlbumService albumService;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private PhotoService photoService;

    private Account skyler;
    private Account julian;

    private static RequestPostProcessor loggedInAs(String email) {
        return jwt().jwt(j -> j.subject(email)).authorities(new SimpleGrantedAuthority("SCOPE_USER"));
    }

    private static Account account(long id, String email) {
        Account a = new Account();
        a.setId(id);
        a.setEmail(email);
        a.setAuthorities("USER");
        return a;
    }

    private static Album album(long id, String name, Account owner) {
        Album a = new Album();
        a.setId(id);
        a.setName(name);
        a.setDescription("desc of " + name);
        a.setAccount(owner);
        return a;
    }

    @BeforeEach
    void setUp() {
        skyler = account(1L, SKYLER);
        julian = account(2L, JULIAN);
        when(accountService.findByEmail(SKYLER)).thenReturn(Optional.of(skyler));
        when(accountService.findByEmail(JULIAN)).thenReturn(Optional.of(julian));
    }

    // ---------- POST /album/albums/add ----------

    @Test
    void addAlbum_returns201AndTheNewAlbum() throws Exception {
        when(albumService.save(any(Album.class))).thenAnswer(inv -> {
            Album a = inv.getArgument(0);
            a.setId(10L);
            return a;
        });

        mockMvc.perform(post("/album/albums/add")
                        .with(loggedInAs(SKYLER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Holiday\",\"description\":\"Goa trip\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Holiday"));

        ArgumentCaptor<Album> saved = ArgumentCaptor.forClass(Album.class);
        verify(albumService).save(saved.capture());
        assertThat(saved.getValue().getAccount()).isSameAs(skyler); // album is owned by the caller
    }

    @Test
    void addAlbum_returns400_whenNameIsBlank() throws Exception {
        mockMvc.perform(post("/album/albums/add")
                        .with(loggedInAs(SKYLER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"description\":\"Goa trip\"}"))
                .andExpect(status().isBadRequest());

        verify(albumService, never()).save(any(Album.class));
    }

    @Test
    void addAlbum_returns401_withoutToken() throws Exception {
        mockMvc.perform(post("/album/albums/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Holiday\",\"description\":\"Goa trip\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- GET /album/albums ----------

    @Test
    void getAllAlbums_returnsMyAlbumsWithTheirPhotos() throws Exception {
        Album holiday = album(10L, "Holiday", skyler);
        Photo beach = new Photo(5L, "Beach", "sunny", "beach.jpg", "xyz-beach.jpg", holiday);
        when(albumService.findByAccount_id(1L)).thenReturn(new Album[] { holiday });
        when(photoService.findByAlbum_id(10L)).thenReturn(List.of(beach));

        mockMvc.perform(get("/album/albums").with(loggedInAs(SKYLER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Holiday"))
                .andExpect(jsonPath("$[0].photos[0].name").value("Beach"))
                .andExpect(jsonPath("$[0].photos[0].fileName").value("xyz-beach.jpg"));
    }

    @Test
    void getAllAlbums_returns401_withoutToken() throws Exception {
        mockMvc.perform(get("/album/albums")).andExpect(status().isUnauthorized());
    }

    // ---------- GET /album/albums/{id} ----------

    @Test
    void getAlbumById_returnsAlbum_forItsOwner() throws Exception {
        when(albumService.findById(10L)).thenReturn(Optional.of(album(10L, "Holiday", skyler)));

        mockMvc.perform(get("/album/albums/10").with(loggedInAs(SKYLER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Holiday"));
    }

    @Test
    void getAlbumById_returns403_forSomeoneElsesAlbum() throws Exception {
        when(albumService.findById(10L)).thenReturn(Optional.of(album(10L, "Holiday", skyler)));

        mockMvc.perform(get("/album/albums/10").with(loggedInAs(JULIAN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAlbumById_returns400_whenAlbumDoesNotExist() throws Exception {
        when(albumService.findById(404L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/album/albums/404").with(loggedInAs(SKYLER)))
                .andExpect(status().isBadRequest());
    }

    // ---------- PUT /album/albums/{id}/update ----------

    @Test
    void updateAlbum_changesNameAndDescription_forOwner() throws Exception {
        when(albumService.findById(10L)).thenReturn(Optional.of(album(10L, "Old", skyler)));
        when(albumService.save(any(Album.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(put("/album/albums/10/update")
                        .with(loggedInAs(SKYLER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New name\",\"description\":\"New desc\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New name"))
                .andExpect(jsonPath("$.description").value("New desc"));
    }

    @Test
    void updateAlbum_returns403_andDoesNotSave_forNonOwner() throws Exception {
        when(albumService.findById(10L)).thenReturn(Optional.of(album(10L, "Old", skyler)));

        mockMvc.perform(put("/album/albums/10/update")
                        .with(loggedInAs(JULIAN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hacked\",\"description\":\"Hacked\"}"))
                .andExpect(status().isForbidden());

        verify(albumService, never()).save(any(Album.class));
    }

    // ---------- DELETE /album/albums/{id}/delete ----------
    // NOTE: we use album id 999 on purpose. The controller really deletes the folder
    // src/main/resources/static/uploads/<id>, so never use an id that has real uploads.

    @Test
    void deleteAlbum_returns202_andDeletes_forOwner() throws Exception {
        Album toDelete = album(999L, "Temp", skyler);
        when(albumService.findById(999L)).thenReturn(Optional.of(toDelete));

        mockMvc.perform(delete("/album/albums/999/delete").with(loggedInAs(SKYLER)))
                .andExpect(status().isAccepted());

        verify(albumService).delete(toDelete);
    }

    @Test
    void deleteAlbum_returns403_andDeletesNothing_forNonOwner() throws Exception {
        when(albumService.findById(999L)).thenReturn(Optional.of(album(999L, "Temp", skyler)));

        mockMvc.perform(delete("/album/albums/999/delete").with(loggedInAs(JULIAN)))
                .andExpect(status().isForbidden());

        verify(albumService, never()).delete(any(Album.class));
    }
}
