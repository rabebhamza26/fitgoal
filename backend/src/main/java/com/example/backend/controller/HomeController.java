package com.example.backend.controller;

import java.util.List;
import com.example.backend.service.HomePageContentService;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {
	private final HomePageContentService contentService;
	public HomeController(HomePageContentService contentService) { this.contentService = contentService; }

	@GetMapping("/api/home")
	public HomePageResponse home() {
		return contentService.get();
	}

	@GetMapping("/api/admin/home")
	public HomePageResponse adminHome() { return contentService.get(); }

	@PutMapping("/api/admin/home")
	public HomePageResponse updateHome(@Valid @RequestBody HomePageResponse content) { return contentService.save(content); }

	public static HomePageResponse defaultHome() {
		return new HomePageResponse(
				new Hero("Coaching personnalisé", "Le meilleur de vous-même,", "à votre rythme.",
						"Un coach, un programme et un accompagnement pensés autour de vos objectifs."),
				new Stats(2500, 4.9, 96),
				List.of(
						new Service(1, "dumbbell", "Coaching sportif",
								"Des séances adaptées à votre niveau et à vos objectifs."),
						new Service(2, "nutrition", "Nutrition équilibrée",
								"Des conseils simples pour construire de bonnes habitudes."),
						new Service(3, "application", "Suivi dans l’application",
								"Retrouvez votre programme et suivez vos progrès."),
						new Service(4, "progress", "Progrès mesurables",
								"Visualisez votre parcours et ajustez votre accompagnement.")),
				List.of(
						new Coach(1, "Alexandre Moreau", "/src/assets/auth-background.png", 5.0,
								"Head Coach & Fondateur", "Musculation & Prise de Masse",
								"Ex-athlète de haut niveau, +8 ans d’expérience dans la transformation physique intensive.",
								List.of("Master STAPS Training & Performance", "BPJEPS AF Dual Option")),
						new Coach(2, "Élodie Bertrand", "/src/assets/img1.png", 4.9,
								"Coach Nutrition & Remise en forme", "Perte de poids & Rééquilibrage",
								"Spécialiste de la nutrition comportementale pour des résultats durables sans frustration.",
								List.of("BTS Diététique", "Certification Precision Nutrition L2", "CQP ALS")),
						new Coach(3, "Marc Vasseur", "/src/assets/auth-background.png", 4.9,
								"Spécialiste Réhabilitation & Posture", "Réhabilitation & Posturologie",
								"Expert en prévention des blessures et renforcement ciblé pour sportifs et séniors.",
								List.of("Diplôme de Kinésithérapie du Sport", "BPJEPS HMDA")),
						new Coach(4, "Sarah Benali", "/src/assets/img1.png", 5.0,
								"Coach Mind & Body", "Yoga, Mobility & Cardio High-Impact",
								"Allie préparation physique intense et maîtrise du souffle pour un équilibre corps-esprit.",
								List.of("Certification Yoga Alliance 500h", "BPJEPS AGFF")),
						new Coach(5, "Yanis Benali", "/images/coaches/coach-yanis.svg", 4.8,
								"Coach en préparation physique", "Force & Mobilité",
								"Yanis construit des séances progressives pour gagner en force et en mobilité.",
								List.of("Licence STAPS", "Préparation physique")),
						new Coach(6, "Emma Laurent", "/images/coaches/coach-emma.svg", 4.9,
								"Coach Pilates", "Pilates & Mobilité",
								"Emma vous aide à retrouver équilibre, souplesse et confiance en mouvement.",
								List.of("Certification Pilates", "Mobilité fonctionnelle"))),
				List.of(
						new Testimonial(1, "/src/assets/img1.png",
								"Sèche & prise de muscle", "4 mois",
								"−12 kg de masse grasse, +4 kg de muscle",
								"Le bilan initial et le suivi hebdomadaire m’ont débloqué. J’ai atteint une forme que je n’aurais jamais crue possible seul !",
								"Thomas D.", 32),
						new Testimonial(2, "/src/assets/auth-background.png",
								"Remise en forme & énergie", "3 mois",
								"−9 kg & une vitalité retrouvée",
								"L’application FitGoal permet de suivre mes repas et exercices partout. Les alertes de mon coach m’ont gardée ultra motivée !",
								"Camille M.", 28),
						new Testimonial(3, "/src/assets/img1.png",
								"Soulagement du mal de dos & renforcement", "6 mois",
								"Disparition des douleurs + posture athlétique",
								"Après des années d’inactivité, Marc m’a réappris à bouger sans me blesser. Un accompagnement d’une précision remarquable.",
								"Julien R.", 41)),
				List.of(
						new Plan(1, false, "Essentiel", "Pour commencer à votre rythme.", 29,
								List.of("Programme personnalisé", "Suivi de progression", "Accès à l’application")),
						new Plan(2, true, "Accompagnement", "Un suivi régulier avec un coach.", 59,
								List.of("Tout le plan Essentiel", "2 échanges coach par mois",
										"Programme ajusté chaque mois", "Conseils nutrition")),
						new Plan(3, false, "Premium", "Un accompagnement complet et rapproché.", 99,
								List.of("Tout le plan Accompagnement", "Suivi coach chaque semaine",
										"Bilan de progression mensuel", "Réponse prioritaire"))));
	}

	public record HomePageResponse(
			Hero hero,
			Stats stats,
			List<Service> services,
			List<Coach> coaches,
			List<Testimonial> testimonials,
			List<Plan> plans) {}

	public record Hero(String badge, String title, String highlight, String description) {}

	public record Stats(int members, double averageRating, int satisfaction) {}

	public record Service(int id, String icon, String title, String description) {}

	public record Coach(
			int id,
			String name,
			String photoUrl,
			double rating,
			String role,
			String specialty,
			String description,
			List<String> diplomas) {}

	public record Testimonial(
			int id,
			String photoUrl,
			String goal,
			String duration,
			String result,
			String quote,
			String name,
			int age) {}

	public record Plan(
			int id,
			boolean highlighted,
			String name,
			String description,
			int priceMonthly,
			List<String> features) {}
}
