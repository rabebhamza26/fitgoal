package com.example.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.example.backend.controller.HomeController;
import com.example.backend.controller.HomeController.HomePageResponse;
import com.example.backend.entity.HomePageContent;
import com.example.backend.repository.HomePageContentRepository;

@Service
public class HomePageContentService {
	private final HomePageContentRepository repository;
	private final ObjectMapper mapper;

	public HomePageContentService(HomePageContentRepository repository, ObjectMapper mapper) {
		this.repository = repository;
		this.mapper = mapper;
	}

	@Transactional(readOnly = true)
	public HomePageResponse get() {
		return repository.findById(1L).map(this::deserialize).orElseGet(HomeController::defaultHome);
	}

	@Transactional
	public HomePageResponse save(HomePageResponse content) {
		if (content == null || content.hero() == null || content.stats() == null || content.services() == null
				|| content.coaches() == null || content.testimonials() == null || content.plans() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le contenu de la page d’accueil est incomplet.");
		}
		try {
			String json = mapper.writeValueAsString(content);
			HomePageContent stored = repository.findById(1L).orElseGet(() -> new HomePageContent(json));
			stored.update(json);
			repository.save(stored);
			return content;
		} catch (JacksonException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le contenu de la page d’accueil est invalide.");
		}
	}

	private HomePageResponse deserialize(HomePageContent stored) {
		try {
			return mapper.readValue(stored.getContentJson(), HomePageResponse.class);
		} catch (JacksonException exception) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Le contenu enregistré de la page d’accueil est invalide.");
		}
	}
}
