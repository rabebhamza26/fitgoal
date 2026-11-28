package com.example.backend.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.example.backend.entity.CoachWorkspaceRecord;
import com.example.backend.repository.CoachWorkspaceRepository;
import com.example.backend.repository.UserRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class CoachReportScheduler {
	private final CoachWorkspaceRepository records;
	private final UserRepository users;
	private final JavaMailSender mail;
	private final ObjectMapper mapper;

	public CoachReportScheduler(CoachWorkspaceRepository records, UserRepository users, JavaMailSender mail, ObjectMapper mapper) {
		this.records = records;
		this.users = users;
		this.mail = mail;
		this.mapper = mapper;
	}

	@Scheduled(cron = "0 0 8 * * MON", zone = "UTC")
	public void sendWeeklyReports() { send("Hebdomadaire", "hebdomadaire"); }

	@Scheduled(cron = "0 0 8 1 * *", zone = "UTC")
	public void sendMonthlyReports() { send("Mensuel", "mensuel"); }

	private void send(String frequency, String period) {
		List<CoachWorkspaceRecord> reports = records.findAllByResourceAndStatus("reports", "ACTIVE");
		for (CoachWorkspaceRecord report : reports) {
			try {
				JsonNode details = mapper.readTree(report.getDetailsJson());
				if (!frequency.equalsIgnoreCase(details.path("frequency").asText(""))) continue;
				var coach = users.findByEmail(report.getCoachEmail()).orElse(null);
				if (coach == null || coach.isArchived() || coach.getStatus() != com.example.backend.entity.UserStatus.ACTIVE) continue;
				SimpleMailMessage message = new SimpleMailMessage();
				message.setTo(coach.getEmail());
				message.setSubject("Votre rapport FitGoal " + period + " : " + report.getTitle());
				message.setText("Bonjour " + coach.getName() + ",\n\n"
						+ "Voici votre rapport périodique « " + report.getTitle() + " ».\n"
						+ "Indicateur : " + details.path("metric").asText("non renseigné") + "\n"
						+ "Période : " + details.path("period").asText(period) + "\n"
						+ "Objectif / seuil : " + details.path("target").asText("non renseigné") + "\n"
						+ "Résumé : " + (report.getSummary() == null ? "aucun résumé" : report.getSummary()) + "\n\n"
						+ "Généré le " + LocalDate.now(ZoneOffset.UTC) + " à " + Instant.now() + ".");
				mail.send(message);
			} catch (MailException ignored) {
				// A later scheduled run can send the report after mail is available again.
			} catch (Exception ignored) {
				// Ignore malformed report definitions and continue with other coaches.
			}
		}
	}
}
