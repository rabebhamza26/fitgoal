# Comptes et données de démonstration

Les exemples ci-dessous sont insérés dans la base `coaching-db` quand le backend démarre avec le profil Spring `demo`. Ce seeder ajoute des données et n’efface pas celles qui existent.

Tous les comptes utilisent le mot de passe `FitGoalDemo2026!` :

| Rôle | E-mail |
| --- | --- |
| Administrateur | `admin.demo@fitgoal.test` |
| Coach | `coach.demo@fitgoal.test` |
| Client | `client.demo@fitgoal.test` |
| Client | `lea.demo@fitgoal.test` |
| Client | `max.demo@fitgoal.test` |
| Client | `ines.demo@fitgoal.test` |
| Client | `adam.demo@fitgoal.test` |

Depuis PowerShell, dans le dossier `backend` :

```powershell
$env:SPRING_PROFILES_ACTIVE = "demo"
mvn.cmd spring-boot:run
```

La base MySQL doit être démarrée. Les seeders ne réinsèrent pas les données si les comptes de démonstration existent déjà.
