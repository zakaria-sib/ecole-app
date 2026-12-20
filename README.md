# Gestion d'École

Application web Java de gestion d'une école : étudiants, enseignants, classes, matières, notes, absences
et moyennes. Projet du module **Programmation avancée** (EMSI, 4IIR).

Trois profils, chacun avec son espace :

| Profil | Fonctionnalités |
|---|---|
| **Administrateur** | tableau de bord (effectifs, moyenne par classe) ; CRUD étudiants, enseignants, classes, matières ; création des comptes avec mot de passe initial ; affectation des matières aux classes et aux enseignants ; désactivation des comptes |
| **Enseignant** | ses couples (classe, matière) ; saisie des notes (une case par étudiant) ; absences ; moyennes de la classe |
| **Étudiant** | ses notes par matière, moyennes par matière et générale, absences ; export du bulletin en CSV |

---

## 1. Technologies

| | |
|---|---|
| Langage | Java 17 (compilé en `--release 17`) |
| Web | Jakarta Servlet 6, JSP, JSTL 3, Bootstrap 5 (CDN) — pas de Spring, pas de Lombok |
| Persistance | JPA / Hibernate ORM 6.4.4, PostgreSQL 17 (pilote 42.7) |
| Sécurité | jBCrypt (hachage des mots de passe) |
| Tests | JUnit 5 + H2 en mémoire (unité de persistance `testPU`) ; tests HTTP de bout en bout (`tests-e2e/`) |
| Build / serveur | Maven (Maven Wrapper fourni), Jetty 12 en développement, `.war` déployable sur Tomcat 10.1 |

---

## 2. Installation de la base PostgreSQL

À faire **une seule fois**, avec le super-utilisateur `postgres` (psql ou pgAdmin) :

```sql
-- Utilisateur DÉDIÉ à l'application, sans aucun privilège d'administration
CREATE USER ecole_app WITH PASSWORD 'choisir-un-mot-de-passe-long';
-- Base dont il est propriétaire : il peut y créer ses tables, et rien d'autre sur le serveur
CREATE DATABASE ecole_db OWNER ecole_app;
```

`ecole_app` n'est **ni** `SUPERUSER`, **ni** `CREATEDB`, **ni** `CREATEROLE` : l'application ne se connecte
jamais en `postgres` (principe du moindre privilège, voir §8).

Les tables sont créées automatiquement au premier démarrage (`hibernate.hbm2ddl.auto=update`), puis un jeu de
données de démonstration est inséré **si la base est vide** (`DataSeeder`).

---

## 3. Variables d'environnement

Aucun identifiant n'est écrit dans le code ni dans `persistence.xml` : `JpaUtil` les lit dans l'environnement.

| Variable | Obligatoire | Défaut | Rôle |
|---|---|---|---|
| `DB_PASSWORD` | **oui** | — | mot de passe de `ecole_app` (l'application refuse de démarrer sans) |
| `DB_USER` | non | `ecole_app` | utilisateur PostgreSQL |
| `DB_URL` | non | `jdbc:postgresql://localhost:5432/ecole_db` | autre base (ex. une base de test) |

PowerShell :

```powershell
# Pour la session en cours seulement
$env:DB_PASSWORD = "le-mot-de-passe"

# Ou de façon permanente pour l'utilisateur Windows (ouvrir ensuite un nouveau terminal)
[Environment]::SetEnvironmentVariable("DB_PASSWORD", "le-mot-de-passe", "User")
```

---

## 4. Lancer l'application

```powershell
cd C:\chemin\vers\ecole_app
.\mvnw.cmd jetty:run                       # http://localhost:8080
.\mvnw.cmd jetty:run "-Djetty.port=8081"   # autre port
```

Le Maven Wrapper (`mvnw.cmd`) télécharge lui-même Maven 3.9.15 : seul un JDK 17+ est nécessaire.
Jetty ne recharge pas le code Java automatiquement (économie de CPU) : `Ctrl+C` puis relancer après une
modification Java ; les JSP, elles, sont recompilées à la volée.

### Tests

```powershell
.\mvnw.cmd test                            # 111 tests JUnit 5 sur H2 en mémoire (aucune base à installer)
.\mvnw.cmd test "-Dtest=NoteServiceTest"   # une seule classe
```

Tests HTTP de bout en bout (bash + curl) : voir [`tests-e2e/LISEZMOI.md`](tests-e2e/LISEZMOI.md).

### Déploiement sur Tomcat 10.1

```powershell
.\mvnw.cmd clean package                   # -> target\ecole-app.war (sans classes de test, ni H2, ni JUnit)
```

Copier le `.war` dans `webapps\` de Tomcat et définir `DB_PASSWORD` (et au besoin `DB_URL`) dans
l'environnement du service Tomcat, par exemple dans `bin\setenv.bat` (fichier à protéger en lecture).
La JSTL est incluse dans le `.war` (Tomcat ne la fournit pas) ; l'API Servlet/JSP ne l'est pas (`provided`).

---

## 5. Comptes de démonstration

Créés par `DataSeeder` au premier démarrage sur une base vide.
**Mots de passe de démonstration uniquement : à changer (ou ne pas utiliser le seeder) en production.**

| Profil | Email | Mot de passe | Remarque |
|---|---|---|---|
| Administrateur | `admin@emsi.ma` | `Admin@123` | |
| Enseignant | `k.alaoui@emsi.ma` | `Prof@123` | JAVA, BDD |
| Enseignant | `s.benali@emsi.ma` | `Prof@123` | RES, SEC |
| Enseignant | `y.idrissi@emsi.ma` | `Prof@123` | MATH |
| Étudiant | `amine.elfassi@etu.emsi.ma` (et 14 autres) | `Etudiant@123` | 4IIR-G1 |

Classes : **4IIR-G1** (JAVA, BDD, RES, SEC — 8 étudiants) et **4IIR-G2** (JAVA, BDD, MATH, SEC — 7 étudiants).
105 notes et 6 absences ; aucune note d'examen en SEC (pour montrer la moyenne à partir d'une seule note).

---

## 6. Architecture

Architecture en couches stricte : une couche n'appelle que la couche juste en dessous.

```
 Navigateur
     │  HTTP
     ▼
 ┌───────────────────────── Filtres (ordre fixé dans web.xml) ─────────────────────────┐
 │ 1. EnTetesSecuriteFilter  CSP, nosniff, X-Frame-Options, Cache-Control              │
 │ 2. CsrfFilter             jeton anti-CSRF exigé sur tout POST                       │
 │ 3. AuthFilter             session ? compte toujours actif ? rôle autorisé (403) ?   │
 └─────────────────────────────────────────────────────────────────────────────────────┘
     │
     ▼
 web/       Servlets (contrôleurs) : lisent les paramètres, appellent un service,
            puis forward vers une JSP ou redirection (Post-Redirect-Get)
     │
     ▼
 service/   Règles métier, validation, calcul des moyennes (Streams),
            frontière des transactions ; lève les exceptions de exception/
     │
     ▼
 dao/       GenericDao<T, ID> + DAO spécifiques : EntityManager, requêtes JPQL paramétrées
     │
     ▼
 entity/    Entités JPA (annotations)  ──►  Hibernate  ──►  PostgreSQL

 WEB-INF/views/   JSP (inaccessibles directement depuis le navigateur)
 util/            JpaUtil (une seule EntityManagerFactory), TransactionUtil, BCrypt, CSRF, CSV, limiteur
```

| Paquetage (`ma.emsi.ecole`) | Contenu |
|---|---|
| `entity` | `Utilisateur` (abstraite) ← `Admin`, `Enseignant`, `Etudiant` ; `Classe`, `Matiere`, `Note`, `Absence`, `TypeNote` |
| `dao` | `GenericDao` (persist, find, merge, remove, findAll, count) et un DAO par entité |
| `service` | `NoteService`, `AbsenceService`, `MoyenneService`, `CalculMoyennes`, `BulletinService`, `AuthService`, services d'administration, DTO immuables pour les vues |
| `exception` | `EcoleException` ← `EntiteIntrouvableException`, `AccesRefuseException`, `DonneeInvalideException` ← `NoteInvalideException`, `SuppressionImpossibleException`, `AuthentificationException` |
| `web` | servlets, filtres, `DemarrageListener` |
| `util` | `JpaUtil`, `TransactionUtil`, `MotDePasseUtil`, `CsrfUtil`, `Csv`, `LimiteurTentatives`, `DataSeeder` |

**Un EntityManager par opération.** `TransactionUtil.executer(em -> ...)` ouvre l'EntityManager, démarre la
transaction, exécute la lambda (`Function<EntityManager, R>`), valide (`commit`) ou annule (`rollback`) en cas
d'exception, et ferme toujours dans un `finally`. L'EntityManager n'est jamais partagé entre threads.

**LAZY + JOIN FETCH.** Toutes les associations sont chargées à la demande (LAZY) pour ne pas lire la moitié de
la base à chaque requête. Quand une vue a besoin d'une association, le DAO la charge dans la même requête SQL
(`JOIN FETCH`), ce qui évite la `LazyInitializationException` après fermeture de l'EntityManager.

---

## 7. Modèle de données

### Héritage JOINED

`Utilisateur` est abstraite, annotée `@Inheritance(strategy = InheritanceType.JOINED)` :

```
 utilisateur (id PK, nom, prenom, email UNIQUE, mot_de_passe_hash, actif)
   ├── admin       (id PK + FK → utilisateur.id)
   ├── enseignant  (id PK + FK → utilisateur.id, specialite)
   └── etudiant    (id PK + FK → utilisateur.id, matricule UNIQUE, date_naissance, classe_id FK)
```

- **Pourquoi JOINED** : chaque sous-classe a des colonnes propres. `SINGLE_TABLE` mettrait tout dans une table
  avec des colonnes vides (pas de `NOT NULL` possible sur `matricule`) ; `TABLE_PER_CLASS` dupliquerait les
  colonnes communes et rendrait l'unicité de l'email et les requêtes polymorphes (`UNION`) coûteuses.
  JOINED garde un schéma normalisé, l'email unique sur une seule table et des clés étrangères vers
  `etudiant` ou `enseignant` précises.
- **Identifiant partagé** : la ligne `utilisateur` est insérée d'abord (identité PostgreSQL), puis la ligne de
  la sous-classe avec **le même `id`**, qui est à la fois sa clé primaire et une clé étrangère vers
  `utilisateur.id`. Lire un étudiant = une jointure sur `id`.

### Associations

| Association | Type | Propriétaire |
|---|---|---|
| Classe — Etudiant | `@OneToMany(mappedBy = "classe")` / `@ManyToOne` | `Etudiant.classe` |
| Etudiant — Note, Absence | `@OneToMany(mappedBy, cascade = ALL, orphanRemoval = true)` | `Note.etudiant`, `Absence.etudiant` |
| Classe — Matiere | `@ManyToMany` → table `classe_matiere` | `Classe.matieres` |
| Enseignant — Matiere | `@ManyToMany` / `mappedBy` → table `enseignant_matiere` | `Enseignant.matieres` |

Les `@ManyToMany` sont des `Set` (et non des `List`) : Hibernate traite une `List` sans index comme un « sac »
(*bag*) : retirer un élément efface puis réinsère toute la collection, et deux sacs ne peuvent pas être chargés
dans la même requête (`MultipleBagFetchException`). Avec un `Set`, la table de jointure a une clé primaire
composée et les suppressions sont ciblées. `equals`/`hashCode` sont fondés sur l'`id` (jamais sur un champ
modifiable comme le code ou l'email).

Contraintes en base : unicité de l'email, du matricule, du code matière, du nom de classe ; une seule note par
(étudiant, matière, type) ; `CHECK` sur la note entre 0 et 20.

---

## 8. Règles métier

- Une note est comprise entre **0 et 20** (`NoteInvalideException`). La saisie d'une classe est « tout ou rien ».
- Un enseignant ne saisit des notes ou des absences **que pour une matière qu'il enseigne**, dans une classe
  **qui a cette matière à son programme** (`AccesRefuseException`), en lecture comme en écriture.
- Moyenne d'une matière : `0,6 × examen + 0,4 × contrôle` si les deux existent, sinon la note présente.
  Moyenne générale pondérée par les coefficients. Calculs en **Streams** (`groupingBy`, `averagingDouble`,
  `EnumMap`, `TreeMap`) dans `CalculMoyennes`.
- Les comptes sont **désactivés**, pas supprimés. Suppression définitive seulement sans historique :
  étudiant sans note ni absence, classe sans étudiant, matière jamais utilisée, enseignant n'ayant saisi
  aucune note (`SuppressionImpossibleException` avec un message explicite).
- Un étudiant désactivé disparaît des formulaires de saisie mais reste dans les moyennes et l'historique.

---

## 9. Sécurité

| Menace | Protection | Où |
|---|---|---|
| Vol de mots de passe | BCrypt coût 12 (sel intégré), jamais de mot de passe en clair ni dans les journaux | `MotDePasseUtil`, `LoginServlet` |
| Énumération des comptes | même message d'erreur et même temps de réponse (BCrypt sur une empreinte factice si l'email n'existe pas) ; état « désactivé » révélé seulement à qui connaît le mot de passe | `AuthService` |
| Force brute | **délai progressif par email ET par IP**, sans verrouillage (voir ci-dessous) | `LimiteurTentatives` |
| Fixation de session | ancienne session invalidée, nouvel identifiant et nouveau jeton CSRF à la connexion | `LoginServlet` |
| Vol de session | cookie `HttpOnly`, `SameSite=Lax`, suivi par cookie seulement (jamais `;jsessionid=` dans l'URL), expiration 30 min | `web.xml` |
| Compte désactivé encore connecté | `actif` revérifié à **chaque** requête : session invalidée | `AuthFilter` |
| Accès hors rôle | `/admin/*`, `/enseignant/*`, `/etudiant/*` réservés au rôle → **403** | `AuthFilter` |
| IDOR (ids modifiés dans l'URL ou un champ caché) | l'utilisateur vient **toujours de la session** ; classe, matière, étudiant, absence revérifiés côté serveur → 403 sans explication | `DroitsSaisie`, `BaseServlet` |
| CSRF | jeton aléatoire (32 octets, `SecureRandom`) par session, champ caché dans chaque formulaire POST, comparaison en temps constant | `CsrfFilter`, `<e:csrf/>` |
| XSS | `<c:out>` partout pour les données utilisateur ; CSP sans script inline ; SRI sur Bootstrap | JSP, `EnTetesSecuriteFilter` |
| Injection SQL | uniquement des requêtes JPQL **paramétrées** (`:param`), aucune concaténation | `dao/` |
| Injection de formule CSV | cellule commençant par `= + - @ TAB CR` préfixée d'une apostrophe ; nom de fichier assaini | `Csv`, `BulletinCsv` |
| Fuite d'informations | pages d'erreur 403/404/500 génériques, aucune trace ; détails seulement dans le journal serveur | `web.xml`, `erreur/*.jsp` |
| Injection dans les journaux | retours à la ligne retirés de l'email avant journalisation | `LoginServlet` |
| Base de données | utilisateur dédié `ecole_app` **sans privilège d'administration** (jamais `postgres`) ; identifiants uniquement par variables d'environnement, rien dans Git | `JpaUtil` |
| Clickjacking, MIME sniffing, cache | `X-Frame-Options: DENY`, `frame-ancestors 'none'`, `nosniff`, `Cache-Control: no-store` | `EnTetesSecuriteFilter` |

### Force brute : délai progressif plutôt que verrouillage (le compromis)

Après **3 échecs pour un même email** ou **10 échecs depuis une même IP** (en 15 minutes), la tentative
suivante n'est acceptée qu'après 1 s, puis 2, 4, 8, 16 s, **plafonné à 30 s**. Pendant le délai, le mot de passe
n'est même pas vérifié (réponse HTTP 429 + `Retry-After`). Une connexion réussie remet à zéro le compteur de
l'email (pas celui de l'IP : sinon un attaquant effacerait ses traces en se connectant à son propre compte).

- **Pourquoi pas un verrouillage** (« compte bloqué après 5 échecs ») : il suffirait de connaître l'email de
  l'administrateur pour l'empêcher de travailler (déni de service). Ici, au pire, il attend 30 s.
- **Le prix à payer** : un attaquant peut maintenir ce délai de 30 s sur un compte en continu ; il ne peut alors
  essayer qu'environ **2 mots de passe par minute** sur ce compte (≈ 2 900 par jour), ce qui, avec BCrypt et un
  mot de passe d'au moins 8 caractères, ne suffit pas à le deviner.
- **Pourquoi deux compteurs** : par email, contre l'attaque d'un compte depuis beaucoup d'IP ; par IP, contre le
  *password spraying* (un mot de passe courant essayé sur beaucoup de comptes). Le seuil par IP est plus élevé
  car plusieurs étudiants peuvent partager l'IP du réseau de l'école.
- **Mémoire bornée** : sinon un attaquant pourrait épuiser la mémoire en essayant des millions d'emails ou
  d'IP inventés (une entrée chacun). Les entrées de plus de 15 min sont supprimées (au plus tard une minute
  après), la table est plafonnée à 10 000 entrées (les plus anciennes partent d'abord : un compte attaqué en ce
  moment reste freiné) et l'email est tronqué à 254 caractères. Au pire, environ 6 Mo.
- **Limites** : compteurs en mémoire (remis à zéro au redémarrage, non partagés entre plusieurs serveurs) ;
  derrière un proxy inverse, il faut configurer le serveur pour que `getRemoteAddr()` donne la vraie IP
  (Tomcat : `RemoteIpValve`) ; l'en-tête `X-Forwarded-For` n'est **jamais** lu directement car le client peut
  l'inventer.

### À faire en production (hors du périmètre du projet)

- HTTPS obligatoire, puis `<secure>true</secure>` pour le cookie de session dans `web.xml`.
- Masquer la version du serveur : Tomcat → attribut `server` du `<Connector>` et
  `ErrorReportValve showReport="false" showServerInfo="false"` dans `server.xml`.
- `hbm2ddl.auto=validate` et un outil de migration (Flyway, Liquibase) au lieu de `update`.
- Un pool de connexions (HikariCP) à la place du pool intégré de Hibernate.
- Un mot de passe de base de données long et aléatoire.

---

## 10. Concepts du cours dans le code

| Concept | Exemples |
|---|---|
| Encapsulation | attributs `private`, getters/setters écrits à la main ; DTO immuables (`final`) |
| Héritage, classe abstraite | `Utilisateur` ← `Admin`/`Enseignant`/`Etudiant` ; `BaseServlet` ← contrôleurs ; `GenericDao<T, ID>` ← DAO |
| Polymorphisme, `instanceof` | `getRole()` abstraite ; `BaseServlet.service()` → `doGet`/`doPost` ; `instanceof Admin` (dernier admin) ; `Writer` (réponse HTTP ou `StringWriter`) |
| Interfaces | `Comparator`, `Function`, `Runnable`, `Consumer` |
| Exceptions personnalisées | hiérarchie `EcoleException` (non vérifiées), traduites en 403/404/400 ou en message |
| Lambdas, interfaces fonctionnelles | `TransactionUtil.executer(em -> ...)`, `executerPuisRediriger(..., () -> service.supprimer(id), ...)`, `FeuilleClasse.moyenneDe(LigneClasse::getMoyenneMatiere)` |
| Streams | `CalculMoyennes`, `MoyenneService`, `EspaceEnseignantService` (`flatMap`), `BulletinService` (`concat`, `distinct`), `ClasseDao` (`toMap`) |
| DAO | `GenericDao` + DAO spécifiques ; requêtes paramétrées |
| E/S, CSV | `BulletinCsv` : `OutputStreamWriter` (UTF-8) + `BufferedWriter`, try-with-resources |
| JPA | annotations, relations, `mappedBy`, `cascade`, `orphanRemoval`, `persist/find/merge/remove`, JPQL, `JOIN FETCH`, `persistence.xml` (unités `ecolePU` et `testPU`) |
| Héritage JPA | `@Inheritance(strategy = JOINED)` |

---

## 11. Passer à MySQL

Grâce à JPA, le code Java ne dépend pas de PostgreSQL. Pour MySQL, il suffit de :

1. remplacer la dépendance `org.postgresql:postgresql` par `com.mysql:mysql-connector-j` dans `pom.xml` ;
2. définir `DB_URL=jdbc:mysql://localhost:3306/ecole_db` (et créer l'utilisateur et la base côté MySQL).

Hibernate détecte le dialecte automatiquement (aucun `hibernate.dialect` n'est fixé). Les noms de tables et de
colonnes évitent les mots réservés, et les identifiants `IDENTITY` correspondent à `AUTO_INCREMENT`.

---

## 12. Scénario de démonstration

Voir [`docs/SCENARIO_DEMO.md`](docs/SCENARIO_DEMO.md) (10 minutes, étape par étape).
