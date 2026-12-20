# Tests de bout en bout (HTTP)

Scripts **bash** (Git Bash sous Windows) qui pilotent l'application avec `curl`, comme un navigateur :
connexion, jeton CSRF, formulaires, téléchargement du CSV. Quelques vérifications lisent la base avec
`psql` (lecture seule) ; les données de test sont créées **et supprimées via l'application**.

Prérequis : `DB_PASSWORD` défini, PostgreSQL 17 installé dans `C:\Program Files\PostgreSQL\17`.

```powershell
# 1. Démarrer un serveur de test sur le port 8081 (les classes de test sont chargées pour /dev/panne)
.\mvnw.cmd jetty:run "-Djetty.port=8081" "-Djetty.testScope=true" *> jetty.log
```
```bash
# 2. Dans Git Bash, à la racine du projet
for n in 4 5 6 7 8; do B=http://localhost:8081 bash tests-e2e/e2e_phase$n.sh | grep -E "KO|RESULTAT"; done
# autre base : DB=ecole_test_db B=http://localhost:8081 bash tests-e2e/e2e_phase5.sh
```

| Script | Vérifie |
|---|---|
| `e2e_phase4.sh` | en-têtes de sécurité, cookie, connexion, fixation de session, rôles (403), CSRF, XSS, déconnexion |
| `e2e_phase5.sh` | CRUD admin, validations, suppressions refusées, affectations, tableau de bord |
| `e2e_phase6.sh` | page 500 générique, IDOR enseignant (GET et POST falsifiés), étudiants désactivés |
| `e2e_phase7.sh` | espace étudiant, export CSV (en-têtes, BOM, format FR, injection de formule), IDOR |
| `e2e_phase8.sh` | dates françaises, délai anti force brute par email et par IP — **à lancer en dernier** |

`e2e_phase8.sh` fait monter le compteur d'échecs de l'IP locale : redémarrer le serveur avant de
relancer les autres scripts (les compteurs sont en mémoire).
