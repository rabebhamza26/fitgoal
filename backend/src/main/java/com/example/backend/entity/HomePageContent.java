package com.example.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "home_page_content")
public class HomePageContent {
	@Id
	private Long id = 1L;
	@Lob
	@Column(name = "content_json", nullable = false)
	private String contentJson;

	protected HomePageContent() {}
	public HomePageContent(String contentJson) { this.contentJson = contentJson; }
	public Long getId() { return id; }
	public String getContentJson() { return contentJson; }
	public void update(String contentJson) { this.contentJson = contentJson; }
}
