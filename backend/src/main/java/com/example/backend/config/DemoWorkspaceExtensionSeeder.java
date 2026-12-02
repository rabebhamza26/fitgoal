package com.example.backend.config;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.example.backend.entity.ClientWorkspaceRecord;
import com.example.backend.entity.CoachWorkspaceRecord;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.entity.UserStatus;
import com.example.backend.repository.ClientWorkspaceRepository;
import com.example.backend.repository.CoachWorkspaceRepository;
import com.example.backend.repository.UserRepository;

/** Extra client and coach examples, safe to re-run on an already-seeded demo database. */
@Component
@Profile("demo")
@Order(2)
public class DemoWorkspaceExtensionSeeder implements ApplicationRunner {
	private static final Logger log = LoggerFactory.getLogger(DemoWorkspaceExtensionSeeder.class);
	private static final String COACH = "coach.demo@fitgoal.test";
	private static final String AMENI_COACH = "ameni@gmail.com";
	private static final String YASMINE_EMAIL = "yasmine@gmail.com";
	private static final String PASSWORD = DemoDataSeeder.DEMO_PASSWORD;
	private final UserRepository users;
	private final PasswordEncoder passwords;
	private final CoachWorkspaceRepository coachRecords;
	private final ClientWorkspaceRepository clientRecords;

	public DemoWorkspaceExtensionSeeder(UserRepository users, PasswordEncoder passwords,
			CoachWorkspaceRepository coachRecords, ClientWorkspaceRepository clientRecords) {
		this.users = users;
		this.passwords = passwords;
		this.coachRecords = coachRecords;
		this.clientRecords = clientRecords;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		ensureCoach();
		ensureYasmineForAmeni();

		User nora = client("Nora Bernard", "client.demo@fitgoal.test", 29, "Gagner en force et retrouver une pratique régulière", "Intermédiaire");
		User lea = client("Léa Petit", "lea.demo@fitgoal.test", 35, "Améliorer mon endurance et ma mobilité", "Débutant");
		users.save(nora);
		users.save(lea);

		User max = client("Maxime Laurent", "max.demo@fitgoal.test", 42, "Perdre 5 kg et reprendre la course", "Débutant");
		User ines = client("Inès Robert", "ines.demo@fitgoal.test", 26, "Préparer mon premier semi-marathon", "Avancé");
		User adam = client("Adam Morel", "adam.demo@fitgoal.test", 38, "Renforcer mon dos et améliorer ma posture", "Intermédiaire");
		users.save(max); users.save(ines); users.save(adam);

		clientLink(nora, "Gagner en force et retrouver une pratique régulière.", "{\"fitnessLevel\":\"Intermédiaire\",\"goals\":\"Gagner en force\"}");
		clientLink(lea, "Améliorer mon endurance et ma mobilité.", "{\"fitnessLevel\":\"Débutant\",\"goals\":\"Endurance et mobilité\"}");
		clientLink(max, "Reprise cardio progressive", "{\"fitnessLevel\":\"Débutant\",\"goals\":\"Reprendre la course\"}");
		clientLink(ines, "Préparation semi-marathon", "{\"fitnessLevel\":\"Avancé\",\"goals\":\"Semi-marathon\"}");
		clientLink(adam, "Posture et renforcement", "{\"fitnessLevel\":\"Intermédiaire\",\"goals\":\"Renforcer le dos\"}");

		coachRecord(null, "exercises", null, "Planche latérale", "Gainage latéral contrôlé, 3 séries de 30 secondes.", "ACTIVE", "{\"muscleGroup\":\"Gainage\",\"sets\":3,\"durationSeconds\":30}");
		coachRecord(null, "programs", null, "Mobilité et posture · 3 semaines", "Routine courte à réaliser à la maison.", "ACTIVE", "{\"weeks\":3,\"sessionsPerWeek\":2,\"focus\":\"Mobilité\"}");
		coachRecord(max.getEmail(), "assignments", max.getEmail(), "Programme de Maxime", "Reprise progressive sur trois semaines.", "ACTIVE", "{\"programName\":\"Reprise en force · 4 semaines\",\"startDate\":\"2026-11-25\"}");
		coachRecord(ines.getEmail(), "assignments", ines.getEmail(), "Programme d’Inès", "Préparation course et récupération.", "ACTIVE", "{\"programName\":\"Mobilité et posture · 3 semaines\",\"startDate\":\"2026-11-26\"}");
		coachRecord(adam.getEmail(), "assignments", adam.getEmail(), "Programme d’Adam", "Mobilité et renforcement du tronc.", "ACTIVE", "{\"programName\":\"Mobilité et posture · 3 semaines\",\"startDate\":\"2026-11-27\"}");

		long tomorrow = Instant.now().plusSeconds(86400L).getEpochSecond();
		coachRecord(max.getEmail(), "sessions", max.getEmail(), "Marche active et mobilité", "Séance d’essai · 35 min", "PLANNED", "{\"scheduledAt\":\"" + Instant.ofEpochSecond(tomorrow) + "\",\"durationMinutes\":35}");
		coachRecord(ines.getEmail(), "sessions", ines.getEmail(), "Fractionné léger", "Séance course · 50 min", "PLANNED", "{\"scheduledAt\":\"" + Instant.ofEpochSecond(tomorrow + 86400L) + "\",\"durationMinutes\":50}");
		coachRecord(adam.getEmail(), "sessions", adam.getEmail(), "Renforcement du tronc", "Séance posture · 40 min", "PLANNED", "{\"scheduledAt\":\"" + Instant.ofEpochSecond(tomorrow + 2 * 86400L) + "\",\"durationMinutes\":40}");

		coachRecord(max.getEmail(), "messages", max.getEmail(), "Première séance", "Je reprends doucement après une longue pause.", "UNREAD", "{\"subject\":\"Première séance\",\"content\":\"Je reprends doucement après une longue pause.\"}");
		coachRecord(ines.getEmail(), "messages", ines.getEmail(), "Plan de course", "Quelle allure viser pour la sortie longue ?", "UNREAD", "{\"subject\":\"Plan de course\",\"content\":\"Quelle allure viser pour la sortie longue ?\"}");
		coachRecord(adam.getEmail(), "metrics", adam.getEmail(), "Mobilité du dos", "Évaluation initiale", "ACTIVE", "{\"measurement\":\"Mobilité\",\"value\":6,\"unit\":\"/10\"}");

		clientRecord(max, "metrics", "Tour de taille", "Première mesure", "ACTIVE", "{\"value\":92,\"unit\":\"cm\",\"goal\":87,\"recordedAt\":\"2026-11-27\"}");
		clientRecord(ines, "metrics", "Distance de course", "Sortie longue de la semaine", "ACTIVE", "{\"value\":12,\"unit\":\"km\",\"goal\":21,\"recordedAt\":\"2026-11-27\"}");
		clientRecord(adam, "metrics", "Mobilité du dos", "Bilan de départ", "ACTIVE", "{\"value\":6,\"unit\":\"/10\",\"goal\":8,\"recordedAt\":\"2026-11-27\"}");
		clientRecord(max, "goals", "Reprendre une activité régulière", "Deux séances par semaine au départ.", "ACTIVE", "{\"target\":2,\"unit\":\"séances par semaine\"}");
		clientRecord(ines, "goals", "Terminer un semi-marathon", "Objectif de course du printemps.", "ACTIVE", "{\"target\":21,\"unit\":\"km\"}");
		clientRecord(adam, "goals", "Améliorer ma posture", "Routine de mobilité quotidienne.", "ACTIVE", "{\"target\":10,\"unit\":\"minutes par jour\"}");
		clientRecord(max, "favorites", "Camille Martin", "Coach favori", "ACTIVE", "{}");
		clientRecord(ines, "favorites", "Camille Martin", "Coach favori", "ACTIVE", "{}");
		clientRecord(adam, "favorites", "Camille Martin", "Coach favori", "ACTIVE", "{}");
		clientRecord(max, "recommendations", "Démarrer progressivement", "Alternez marche rapide et marche normale pendant les premières sorties.", "PENDING", "{\"content\":\"Alternez marche rapide et marche normale pour reprendre progressivement.\"}");
		clientRecord(ines, "chat-messages", "Préparation course", "Garde une allure confortable sur la sortie longue.", "ACTIVE", "{\"question\":\"Comment réussir ma sortie longue ?\",\"answer\":\"Garde une allure confortable et augmente la distance progressivement.\"}");
	}

	private void ensureCoach() {
		User coach = users.findByEmail(COACH).orElseGet(() ->
				new User("Camille Martin", COACH, passwords.encode(PASSWORD), Role.COACH));
		coach.setSpecialties("Musculation, remise en forme, mobilité");
		coach.setCredentials("BPJEPS AF · Certification nutrition sportive");
		users.save(coach);
	}

	private void ensureYasmineForAmeni() {
		User coach = users.findByEmailIgnoreCase(AMENI_COACH).orElse(null);
		if (coach == null || coach.getRole() != Role.COACH || coach.getStatus() != UserStatus.ACTIVE || coach.isArchived()) {
			log.warn("Yasmine demo data not seeded: active coach account {} was not found.", AMENI_COACH);
			return;
		}

		User yasmine = users.findByEmailIgnoreCase(YASMINE_EMAIL).orElseGet(() ->
				new User("Yasmine Hamza", YASMINE_EMAIL, passwords.encode(PASSWORD), Role.CLIENT));

		addAmeniRecord(coach.getEmail(), "clients", YASMINE_EMAIL, "Yasmine Hamza",
				"Dossier de démonstration ; informations personnelles à confirmer.", "ACTIVE", "{}");
		String programTitle = "Parcours découverte · exemple à valider";
		addAmeniRecord(coach.getEmail(), "programs", null, programTitle,
				"Structure de démonstration à adapter après échange avec Yasmine.",
				"ACTIVE", "{\"durationWeeks\":4,\"sessionsPerWeek\":2,\"goal\":\"À définir avec la cliente\",\"level\":\"À évaluer\"}");
		addAmeniRecord(coach.getEmail(), "assignments", YASMINE_EMAIL, "Parcours découverte de Yasmine",
				"Exemple de programme ; à valider avant le démarrage.",
				"ACTIVE", "{\"programName\":\"" + programTitle + "\",\"durationWeeks\":4,\"frequency\":2,\"objective\":\"À définir avec la cliente\"}");
		Instant nextSession = Instant.now().plus(Duration.ofDays(1));
		addAmeniRecord(coach.getEmail(), "sessions", YASMINE_EMAIL, "Bilan de démarrage · créneau à confirmer",
				"Créneau de démonstration, à confirmer avec Yasmine avant toute séance.",
				"DRAFT", "{\"scheduledAt\":\"" + nextSession + "\",\"durationMinutes\":30}");

		if (yasmine.getRole() != Role.CLIENT || yasmine.getStatus() != UserStatus.ACTIVE || yasmine.isArchived()) {
			log.warn("Yasmine's coach dossier was created, but her client dashboard data was not seeded: {} is not an active client account.", YASMINE_EMAIL);
			return;
		}

		yasmine.setName("Yasmine Hamza");
		users.save(yasmine);
		addYasmineRecord(coach.getEmail(), "goals", "Objectif sportif à définir",
				"À compléter avec le coach avant le début du programme.", "ACTIVE", "{}");
		addYasmineRecord(coach.getEmail(), "recommendations", "Parcours de démonstration",
				"Exemple à discuter avec le coach ; ce contenu ne constitue pas un programme personnalisé.",
				"PENDING", "{\"content\":\"Confirmer les objectifs et le niveau avec le coach avant de commencer.\"}");
		log.info("Seeded demo client Yasmine Hamza for coach {}.", coach.getEmail());
	}

	private void addAmeniRecord(String coachEmail, String resource, String clientEmail, String title, String summary, String status, String details) {
		boolean exists = coachRecords.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc(coachEmail, resource).stream()
				.anyMatch(record -> record.getTitle().equalsIgnoreCase(title)
						&& java.util.Objects.equals(record.getClientEmail(), clientEmail));
		if (!exists) coachRecords.save(new CoachWorkspaceRecord(coachEmail, resource, clientEmail,
				title, summary, status, details));
	}

	private void addYasmineRecord(String coachEmail, String resource, String title, String summary, String status, String details) {
		boolean exists = clientRecords.findAllByClientEmailAndResourceOrderByUpdatedAtDesc(YASMINE_EMAIL, resource).stream()
				.anyMatch(record -> record.getTitle().equalsIgnoreCase(title)
						&& coachEmail.equalsIgnoreCase(record.getCoachEmail()));
		if (!exists) clientRecords.save(new ClientWorkspaceRecord(YASMINE_EMAIL, coachEmail, null,
				resource, title, summary, status, details));
	}

	private User client(String name, String email, int age, String goals, String level) {
		User user = users.findByEmail(email).orElseGet(() -> new User(name, email, passwords.encode(PASSWORD), Role.CLIENT));
		user.setAge(age);
		user.setHeightCm(new BigDecimal("170.00"));
		user.setWeightKg(new BigDecimal("70.00"));
		user.setGoals(goals);
		user.setFitnessLevel(level);
		return user;
	}

	private void clientLink(User client, String summary, String details) {
		boolean exists = coachRecords.existsByCoachEmailAndResourceAndClientEmailIgnoreCase(
				COACH, "clients", client.getEmail());
		if (!exists) coachRecords.save(new CoachWorkspaceRecord(COACH, "clients", client.getEmail(),
				client.getName(), summary, "ACTIVE", details));
	}

	private void coachRecord(String clientEmail, String resource, String relatedClient, String title, String summary, String status, String details) {
		boolean exists = coachRecords.findAllByCoachEmailAndResourceOrderByUpdatedAtDesc(COACH, resource).stream()
				.anyMatch(record -> record.getTitle().equalsIgnoreCase(title));
		if (!exists) coachRecords.save(new CoachWorkspaceRecord(COACH, resource, relatedClient, title, summary, status, details));
	}

	private void clientRecord(User user, String resource, String title, String summary, String status, String details) {
		boolean exists = clientRecords.findAllByClientEmailAndResourceOrderByUpdatedAtDesc(user.getEmail(), resource).stream()
				.anyMatch(record -> record.getTitle().equalsIgnoreCase(title));
		if (!exists) clientRecords.save(new ClientWorkspaceRecord(user.getEmail(), COACH, null, resource, title, summary, status, details));
	}
}
