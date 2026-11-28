package com.example.backend.config;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.backend.entity.AccessPolicy;
import com.example.backend.entity.AdminAuditLog;
import com.example.backend.entity.AiConfigHistory;
import com.example.backend.entity.AiConfigProfile;
import com.example.backend.entity.AiConfigRule;
import com.example.backend.entity.AiCostAlert;
import com.example.backend.entity.AiModel;
import com.example.backend.entity.AiModuleSettings;
import com.example.backend.entity.AiUsageLog;
import com.example.backend.entity.AnalyticsAlert;
import com.example.backend.entity.AnalyticsDashboard;
import com.example.backend.entity.BillingSettings;
import com.example.backend.entity.CustomAccessRole;
import com.example.backend.entity.DiscountCode;
import com.example.backend.entity.HomePageContent;
import com.example.backend.entity.ModerationAction;
import com.example.backend.entity.ModerationReport;
import com.example.backend.entity.ModerationTerm;
import com.example.backend.entity.PaymentGateway;
import com.example.backend.entity.PermissionDefinition;
import com.example.backend.entity.RoleAssignmentAudit;
import com.example.backend.entity.ScheduledAnalyticsReport;
import com.example.backend.repository.AccessPolicyRepository;
import com.example.backend.repository.AdminAuditLogRepository;
import com.example.backend.repository.AiConfigHistoryRepository;
import com.example.backend.repository.AiConfigProfileRepository;
import com.example.backend.repository.AiConfigRuleRepository;
import com.example.backend.repository.AiCostAlertRepository;
import com.example.backend.repository.AiModelRepository;
import com.example.backend.repository.AiModuleSettingsRepository;
import com.example.backend.repository.AiUsageLogRepository;
import com.example.backend.repository.AnalyticsAlertRepository;
import com.example.backend.repository.AnalyticsDashboardRepository;
import com.example.backend.repository.BillingSettingsRepository;
import com.example.backend.repository.CustomAccessRoleRepository;
import com.example.backend.repository.DiscountCodeRepository;
import com.example.backend.repository.HomePageContentRepository;
import com.example.backend.repository.ModerationActionRepository;
import com.example.backend.repository.ModerationReportRepository;
import com.example.backend.repository.ModerationTermRepository;
import com.example.backend.repository.PaymentGatewayRepository;
import com.example.backend.repository.PermissionDefinitionRepository;
import com.example.backend.repository.RoleAssignmentAuditRepository;
import com.example.backend.repository.ScheduledAnalyticsReportRepository;
import com.example.backend.repository.UserRepository;

@Component
@Profile("demo")
@Order(3)
public class DemoDatabaseCompletenessSeeder implements ApplicationRunner {
	private final AccessPolicyRepository accessPolicies;
	private final AdminAuditLogRepository adminAuditLogs;
	private final AiConfigHistoryRepository aiHistory;
	private final AiConfigProfileRepository aiProfiles;
	private final AiConfigRuleRepository aiRules;
	private final AiCostAlertRepository aiCostAlerts;
	private final AiModelRepository aiModels;
	private final AiModuleSettingsRepository aiSettings;
	private final AiUsageLogRepository aiUsageLogs;
	private final AnalyticsAlertRepository analyticsAlerts;
	private final AnalyticsDashboardRepository analyticsDashboards;
	private final BillingSettingsRepository billingSettings;
	private final CustomAccessRoleRepository customRoles;
	private final DiscountCodeRepository discountCodes;
	private final HomePageContentRepository homeContent;
	private final ModerationActionRepository moderationActions;
	private final ModerationReportRepository moderationReports;
	private final ModerationTermRepository moderationTerms;
	private final PaymentGatewayRepository paymentGateways;
	private final PermissionDefinitionRepository permissions;
	private final RoleAssignmentAuditRepository roleAudit;
	private final ScheduledAnalyticsReportRepository scheduledReports;
	private final UserRepository users;

	public DemoDatabaseCompletenessSeeder(
			AccessPolicyRepository accessPolicies, AdminAuditLogRepository adminAuditLogs,
			AiConfigHistoryRepository aiHistory, AiConfigProfileRepository aiProfiles,
			AiConfigRuleRepository aiRules, AiCostAlertRepository aiCostAlerts,
			AiModelRepository aiModels, AiModuleSettingsRepository aiSettings,
			AiUsageLogRepository aiUsageLogs, AnalyticsAlertRepository analyticsAlerts,
			AnalyticsDashboardRepository analyticsDashboards, BillingSettingsRepository billingSettings,
			CustomAccessRoleRepository customRoles, DiscountCodeRepository discountCodes,
			HomePageContentRepository homeContent, ModerationActionRepository moderationActions,
			ModerationReportRepository moderationReports, ModerationTermRepository moderationTerms,
			PaymentGatewayRepository paymentGateways, PermissionDefinitionRepository permissions,
			RoleAssignmentAuditRepository roleAudit, ScheduledAnalyticsReportRepository scheduledReports,
			UserRepository users) {
		this.accessPolicies = accessPolicies;
		this.adminAuditLogs = adminAuditLogs;
		this.aiHistory = aiHistory;
		this.aiProfiles = aiProfiles;
		this.aiRules = aiRules;
		this.aiCostAlerts = aiCostAlerts;
		this.aiModels = aiModels;
		this.aiSettings = aiSettings;
		this.aiUsageLogs = aiUsageLogs;
		this.analyticsAlerts = analyticsAlerts;
		this.analyticsDashboards = analyticsDashboards;
		this.billingSettings = billingSettings;
		this.customRoles = customRoles;
		this.discountCodes = discountCodes;
		this.homeContent = homeContent;
		this.moderationActions = moderationActions;
		this.moderationReports = moderationReports;
		this.moderationTerms = moderationTerms;
		this.paymentGateways = paymentGateways;
		this.permissions = permissions;
		this.roleAudit = roleAudit;
		this.scheduledReports = scheduledReports;
		this.users = users;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		seedPermissionsAndRoles();
		seedAi();
		seedAnalytics();
		seedBilling();
		seedModeration();
		seedAuditAndPolicies();
		seedHomeContent();
	}

	private void seedPermissionsAndRoles() {
		if (permissions.count() == 0) {
			permissions.save(new PermissionDefinition("users:manage", "users", "Gestion des utilisateurs"));
			permissions.save(new PermissionDefinition("moderation:manage", "moderation", "Modération des contenus"));
			permissions.save(new PermissionDefinition("billing:manage", "billing", "Gestion des abonnements"));
			permissions.save(new PermissionDefinition("analytics:read", "analytics", "Statistiques globales"));
			permissions.save(new PermissionDefinition("ai:manage", "ai", "Configuration du module IA"));
			permissions.save(new PermissionDefinition("roles:manage", "roles", "Gestion des rôles"));
		}
		if (customRoles.count() == 0) {
			customRoles.save(new CustomAccessRole("Administrateur global", "Tous les modules", "users:manage,moderation:manage,billing:manage,analytics:read,ai:manage,roles:manage", true));
			customRoles.save(new CustomAccessRole("Gestionnaire utilisateurs", "Gestion des comptes", "users:manage", true));
			customRoles.save(new CustomAccessRole("Modérateur", "Gestion de la modération", "moderation:manage", true));
		}
	}

	private void seedAi() {
		AiModel model = null;
		if (aiModels.count() == 0) {
			model = aiModels.save(new AiModel("FitGoal IA", "EXTERNAL", "demo-model", null, null, false, new BigDecimal("0.00050000")));
		} else {
			model = aiModels.findAll().get(0);
		}
		if (!aiSettings.findById(1L).isPresent()) {
			AiModuleSettings settings = new AiModuleSettings();
			settings.update(true, true, true, true, 1000, 2048, "filtrage sécurité actif", model.getId(), null);
			aiSettings.save(settings);
		}
		if (aiProfiles.count() == 0) {
			aiProfiles.save(new AiConfigProfile("Mode performance", 2000, 4096, model.getId(), "recommandations,chatbot,generation"));
			aiProfiles.save(new AiConfigProfile("Mode économie", 300, 1024, model.getId(), "recommandations"));
		}
		if (aiRules.count() == 0) {
			aiRules.save(new AiConfigRule("Blocage contenu sensible", "BLOCK", "violence,harcelement,contenu-explicite", true));
			aiRules.save(new AiConfigRule("Limite mensuelle", "QUOTA", "50", true));
		}
		if (aiCostAlerts.count() == 0) aiCostAlerts.save(new AiCostAlert("admin.demo@fitgoal.test", new BigDecimal("25.0000")));
		if (aiHistory.count() == 0) aiHistory.save(new AiConfigHistory("admin.demo@fitgoal.test", "CONFIGURATION_INITIALE", "Données de démonstration ajoutées."));
		if (aiUsageLogs.count() == 0) {
			aiUsageLogs.save(new AiUsageLog(model.getId(), "chatbot", 42, 3800L, new BigDecimal("1.900000"), "SUCCESS"));
			aiUsageLogs.save(new AiUsageLog(model.getId(), "recommendation", 18, 2200L, new BigDecimal("1.100000"), "SUCCESS"));
		}
	}

	private void seedAnalytics() {
		if (analyticsDashboards.count() == 0) {
			analyticsDashboards.save(new AnalyticsDashboard("Vue exécutive", "users,revenue,activity,retention", "admin.demo@fitgoal.test"));
			analyticsDashboards.save(new AnalyticsDashboard("Performance coaching", "coaches,subscriptions,attendance", "admin.demo@fitgoal.test"));
		}
		if (analyticsAlerts.count() == 0) {
			analyticsAlerts.save(new AnalyticsAlert("Revenus faibles", "revenue", "<", new BigDecimal("1000.00"), "admin.demo@fitgoal.test"));
			analyticsAlerts.save(new AnalyticsAlert("Fort taux d’attrition", "retention", "<", new BigDecimal("70.00"), "admin.demo@fitgoal.test"));
		}
		if (scheduledReports.count() == 0) {
			ScheduledAnalyticsReport weekly = new ScheduledAnalyticsReport("Rapport hebdomadaire", "admin.demo@fitgoal.test", "WEEKLY", "users,revenue,activity");
			scheduledReports.save(weekly);
		}
	}

	private void seedBilling() {
		if (billingSettings.count() == 0) billingSettings.save(new BillingSettings("EUR", new BigDecimal("20.00")));
		if (discountCodes.count() == 0) {
			discountCodes.save(new DiscountCode("FITGOAL10", new BigDecimal("10.00"), Instant.now().plusSeconds(90L * 86400), "Réduction de lancement"));
			discountCodes.save(new DiscountCode("BIENVENUE20", new BigDecimal("20.00"), Instant.now().plusSeconds(60L * 86400), "Offre nouveau membre"));
		}
		if (paymentGateways.count() == 0) {
			paymentGateways.save(new PaymentGateway("Carte bancaire", "STRIPE", "EUR", true));
			paymentGateways.save(new PaymentGateway("Paiement local", "MANUAL", "EUR", true));
		}
	}

	private void seedModeration() {
		if (moderationTerms.count() == 0) {
			moderationTerms.save(new ModerationTerm("KEYWORD", "scam", "Motif suspect"));
			moderationTerms.save(new ModerationTerm("KEYWORD", "spam", "Contenu promotionnel non sollicité"));
			moderationTerms.save(new ModerationTerm("SENSITIVE", "harcelement", "Contenu de harcèlement"));
		}
		if (moderationReports.count() > 0 && moderationActions.count() == 0) {
			ModerationReport report = moderationReports.findAll().get(0);
			moderationActions.save(new ModerationAction(report.getId(), "admin.demo@fitgoal.test", "REVIEWED", "Signalement vérifié lors du chargement des données de démonstration."));
		}
	}

	private void seedAuditAndPolicies() {
		if (accessPolicies.count() == 0) {
			accessPolicies.save(new AccessPolicy("Accès utilisateurs", "/api/admin/users/**", "users:manage", "ALLOW", true));
			accessPolicies.save(new AccessPolicy("Accès modération", "/api/admin/moderation/**", "moderation:manage", "ALLOW", true));
			accessPolicies.save(new AccessPolicy("Accès abonnements", "/api/admin/billing/**", "billing:manage", "ALLOW", true));
		}
		users.findByEmail("admin.demo@fitgoal.test").ifPresent(admin -> {
			if (adminAuditLogs.count() == 0) adminAuditLogs.save(new AdminAuditLog(admin.getEmail(), admin.getId(), "DEMO_SEED", "Données de démonstration initialisées."));
		});
		users.findByEmail("client.demo@fitgoal.test").ifPresent(client -> {
			if (roleAudit.count() == 0) roleAudit.save(new RoleAssignmentAudit("admin.demo@fitgoal.test", client.getEmail(), "CLIENT_PROVISIONED", "CLIENT", null, "CLIENT"));
		});
	}

	private void seedHomeContent() {
		if (homeContent.count() == 0) {
			homeContent.save(new HomePageContent("""
					{"title":"Atteignez vos objectifs avec FitGoal","subtitle":"Accompagnement sportif personnalisé","featured":true}
					"""));
		}
	}
}
