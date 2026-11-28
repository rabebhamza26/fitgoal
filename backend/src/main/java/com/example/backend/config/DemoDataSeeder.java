package com.example.backend.config;

import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import com.example.backend.entity.*;
import com.example.backend.repository.*;

/** Additive sample data for local testing. Enabled only with the "demo" profile. */
@Component
@Profile("demo")
@Order(1)
public class DemoDataSeeder implements ApplicationRunner {
	public static final String DEMO_PASSWORD = "FitGoalDemo2026!";
	private static final String ADMIN_EMAIL = "admin.demo@fitgoal.test";
	private static final String COACH_EMAIL = "coach.demo@fitgoal.test";
	private static final String CLIENT_EMAIL = "client.demo@fitgoal.test";
	private static final String SECOND_CLIENT_EMAIL = "lea.demo@fitgoal.test";

	private final UserRepository users;
	private final PasswordEncoder passwords;
	private final CoachWorkspaceRepository coachRecords;
	private final ClientWorkspaceRepository clientRecords;
	private final GlobalPlanRepository plans;
	private final GlobalSubscriptionRepository subscriptions;
	private final BillingInvoiceRepository invoices;
	private final BillingPaymentRepository payments;
	private final ModerationReportRepository reports;

	public DemoDataSeeder(UserRepository users, PasswordEncoder passwords, CoachWorkspaceRepository coachRecords,
			ClientWorkspaceRepository clientRecords, GlobalPlanRepository plans,
			GlobalSubscriptionRepository subscriptions, BillingInvoiceRepository invoices,
			BillingPaymentRepository payments, ModerationReportRepository reports) {
		this.users = users;
		this.passwords = passwords;
		this.coachRecords = coachRecords;
		this.clientRecords = clientRecords;
		this.plans = plans;
		this.subscriptions = subscriptions;
		this.invoices = invoices;
		this.payments = payments;
		this.reports = reports;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (users.existsByEmailIgnoreCase(ADMIN_EMAIL)) return;

		User admin = users.save(new User("Admin Démo", ADMIN_EMAIL, passwords.encode(DEMO_PASSWORD), Role.ADMIN));
		User coach = new User("Camille Martin", COACH_EMAIL, passwords.encode(DEMO_PASSWORD), Role.COACH);
		coach.setSpecialties("Musculation, remise en forme, mobilité");
		coach.setCredentials("BPJEPS AF · Certification nutrition sportive");
		coach = users.save(coach);

		User client = new User("Nora Bernard", CLIENT_EMAIL, passwords.encode(DEMO_PASSWORD), Role.CLIENT);
		client.setAge(29);
		client.setHeightCm(new BigDecimal("168.00"));
		client.setWeightKg(new BigDecimal("67.50"));
		client.setGoals("Gagner en force et retrouver une pratique régulière.");
		client.setFitnessLevel("Intermédiaire");
		client = users.save(client);

		User secondClient = new User("Léa Petit", SECOND_CLIENT_EMAIL, passwords.encode(DEMO_PASSWORD), Role.CLIENT);
		secondClient.setAge(35);
		secondClient.setHeightCm(new BigDecimal("162.00"));
		secondClient.setWeightKg(new BigDecimal("71.00"));
		secondClient.setGoals("Améliorer mon endurance et ma mobilité.");
		secondClient.setFitnessLevel("Débutant");
		users.save(secondClient);

		coachRecords.save(new CoachWorkspaceRecord(COACH_EMAIL, "clients", CLIENT_EMAIL, "Nora Bernard",
				"Objectif force · niveau intermédiaire", "ACTIVE", "{\"fitnessLevel\":\"Intermédiaire\",\"goals\":\"Gagner en force\"}"));
		coachRecords.save(new CoachWorkspaceRecord(COACH_EMAIL, "clients", SECOND_CLIENT_EMAIL, "Léa Petit",
				"Reprise progressive · débutante", "ACTIVE", "{\"fitnessLevel\":\"Débutant\",\"goals\":\"Endurance et mobilité\"}"));
		coachRecords.save(new CoachWorkspaceRecord(COACH_EMAIL, "exercises", null, "Squat goblet",
				"Mouvement contrôlé, dos neutre.", "ACTIVE", "{\"muscleGroup\":\"Jambes\",\"sets\":3,\"reps\":12,\"equipment\":\"Haltère\"}"));
		coachRecords.save(new CoachWorkspaceRecord(COACH_EMAIL, "sessions", CLIENT_EMAIL, "Séance renforcement A",
				"Bas du corps et gainage · 45 min", "PLANNED", "{\"scheduledAt\":\"2026-12-02T18:00:00Z\",\"durationMinutes\":45}"));
		coachRecords.save(new CoachWorkspaceRecord(COACH_EMAIL, "programs", null, "Reprise en force · 4 semaines",
				"Trois séances progressives par semaine.", "ACTIVE", "{\"weeks\":4,\"sessionsPerWeek\":3,\"focus\":\"Force générale\"}"));
		coachRecords.save(new CoachWorkspaceRecord(COACH_EMAIL, "assignments", CLIENT_EMAIL, "Programme de Nora",
				"Programme démarré cette semaine.", "ACTIVE", "{\"programName\":\"Reprise en force · 4 semaines\",\"startDate\":\"2026-11-24\"}"));
		coachRecords.save(new CoachWorkspaceRecord(COACH_EMAIL, "offers", null, "Suivi individuel mensuel",
				"Programme personnalisé et point hebdomadaire.", "ACTIVE", "{\"price\":69,\"durationDays\":30,\"features\":[\"Programme personnalisé\",\"Point hebdomadaire\"]}"));
		coachRecords.save(new CoachWorkspaceRecord(COACH_EMAIL, "subscriptions", CLIENT_EMAIL, "Suivi individuel mensuel",
				"Abonnement actif depuis le 24 novembre.", "ACTIVE", "{\"price\":69,\"durationDays\":30}"));
		coachRecords.save(new CoachWorkspaceRecord(COACH_EMAIL, "messages", CLIENT_EMAIL, "Question sur la séance",
				"Puis-je remplacer les fentes si mon genou est sensible ?", "UNREAD", "{\"subject\":\"Question sur la séance\",\"content\":\"Puis-je remplacer les fentes si mon genou est sensible ?\"}"));
		coachRecords.save(new CoachWorkspaceRecord(COACH_EMAIL, "metrics", CLIENT_EMAIL, "Assiduité de novembre",
				"8 séances réalisées sur 10 prévues.", "ACTIVE", "{\"measurement\":\"Assiduité\",\"value\":80}"));

		clientRecords.save(new ClientWorkspaceRecord(CLIENT_EMAIL, COACH_EMAIL, null, "metrics", "Poids de départ",
				"Première mesure enregistrée.", "ACTIVE", "{\"value\":67.5,\"unit\":\"kg\",\"goal\":64,\"recordedAt\":\"2026-11-24\"}"));
		clientRecords.save(new ClientWorkspaceRecord(CLIENT_EMAIL, COACH_EMAIL, null, "goals", "Bouger trois fois par semaine",
				"Objectif défini avec Camille.", "ACTIVE", "{\"target\":3,\"unit\":\"séances par semaine\"}"));
		clientRecords.save(new ClientWorkspaceRecord(CLIENT_EMAIL, COACH_EMAIL, null, "favorites", "Camille Martin",
				"Coach favori", "ACTIVE", "{}"));
		clientRecords.save(new ClientWorkspaceRecord(CLIENT_EMAIL, COACH_EMAIL, null, "recommendations", "Récupération après l’entraînement",
				"Prévoyez une journée légère après les séances intenses.", "PENDING", "{\"content\":\"Hydratez-vous et gardez une journée de récupération après les séances intenses.\"}"));
		clientRecords.save(new ClientWorkspaceRecord(CLIENT_EMAIL, COACH_EMAIL, null, "chat-messages", "Comment progresser au squat ?",
				"Augmentez la charge progressivement et gardez une technique stable.", "ACTIVE", "{\"question\":\"Comment progresser au squat ?\",\"answer\":\"Augmentez la charge progressivement et gardez une technique stable.\"}"));

		GlobalPlan plan = plans.save(new GlobalPlan("Essentiel Démo", new BigDecimal("29.00"), "EUR", 30,
				"Forfait de démonstration pour les parcours de facturation.", "Accès à l’application · suivi de progression", true));
		GlobalSubscription subscription = new GlobalSubscription(CLIENT_EMAIL, COACH_EMAIL, plan.getId(),
				Instant.now().minusSeconds(7 * 86400L), Instant.now().plusSeconds(23 * 86400L), null);
		subscription.setStatus("ACTIVE");
		subscription = subscriptions.save(subscription);
		BillingInvoice invoice = invoices.save(new BillingInvoice("INV-DEMO-0001", CLIENT_EMAIL, "Forfait Essentiel Démo",
				new BigDecimal("29.00"), new BigDecimal("0.00"), new BigDecimal("29.00"), "EUR",
				Instant.now().plusSeconds(23 * 86400L), "12 rue des Sports, 75011 Paris"));
		BillingPayment payment = new BillingPayment(subscription.getId(), invoice.getId(), CLIENT_EMAIL, COACH_EMAIL,
				new BigDecimal("29.00"), "EUR");
		payment.setStatus("PAID");
		payments.save(payment);

		ModerationReport report = new ModerationReport();
		report.create("PROGRAM", "Programme de test à vérifier", "Contenu de démonstration utilisé pour tester le parcours de modération.",
				COACH_EMAIL, "Vérification des informations et du contenu.", "Programme", "LOW", ADMIN_EMAIL);
		reports.save(report);
	}
}
