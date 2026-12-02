package com.example.backend.service;

import static com.example.backend.service.TestSupport.status;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import com.example.backend.controller.HomeController;
import com.example.backend.controller.HomeController.HomePageResponse;
import com.example.backend.entity.HomePageContent;
import com.example.backend.repository.HomePageContentRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class HomePageContentServiceTest {
    @Mock HomePageContentRepository repository;
    ObjectMapper mapper = JsonMapper.builder().build();
    HomePageContentService service;

    @org.junit.jupiter.api.BeforeEach void init() { service = new HomePageContentService(repository, mapper); }

    @Test void getReturnsDefaultWhenNothingStored() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        assertNotNull(service.get());
    }
    @Test void getDeserializesStoredContent() throws Exception {
        String json = mapper.writeValueAsString(HomeController.defaultHome());
        when(repository.findById(1L)).thenReturn(Optional.of(new HomePageContent(json)));
        assertNotNull(service.get().hero());
    }
    @Test void getWithCorruptedJsonReturns500() {
        when(repository.findById(1L)).thenReturn(Optional.of(new HomePageContent("{pas du json")));
        status(HttpStatus.INTERNAL_SERVER_ERROR, () -> service.get());
    }
    @Test void saveIncompleteContentReturns400() {
        status(HttpStatus.BAD_REQUEST, () -> service.save(null));
        status(HttpStatus.BAD_REQUEST, () -> service.save(mock(HomePageResponse.class)));
    }
    @Test void saveValidContentPersists() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        HomePageResponse content = HomeController.defaultHome();
        assertSame(content, service.save(content));
        verify(repository).save(any(HomePageContent.class));
    }
}