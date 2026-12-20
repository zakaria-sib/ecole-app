# Scénario de démonstration — 10 minutes

Fil conducteur : **un administrateur organise, un enseignant saisit, un étudiant consulte**, et à chaque
étape on montre une règle métier, un concept du cours et une protection de sécurité.

## Avant la présentation (5 min, hors chrono)

1. Terminal 1 : `.\mvnw.cmd jetty:run` (redémarrer juste avant : les compteurs anti force brute sont remis à zéro).
2. Terminal 2 : `.\mvnw.cmd test` déjà lancé, résultat **`Tests run: 111, Failures: 0`** visible à l'écran.
3. Terminal 3 : psql ouvert sur `ecole_db` en tant que `ecole_app` (pour montrer le schéma JOINED).
4. **Deux navigateurs** (ou une fenêtre normale + une fenêtre privée) : sessions séparées pour deux comptes.
5. Outils de développement (F12) prêts : onglets *Application → Cookies* et *Elements*.
6. Excel ouvert (pour le CSV).
7. Ids utiles (base de démonstration) : matières JAVA = 1, BDD = 2, RES = 3, SEC = 4, MATH = 5 ;
   classes 4IIR-G1 = 1, 4IIR-G2 = 2 ; étudiant `anas.zniber` (G2) = id 19.

---

## 0:00 – 0:45 · Présentation et architecture

*Écran : le diagramme du README (§6).*

> « Application Java web sans framework : servlets et JSP pour la vue, JPA/Hibernate pour la persistance,
> PostgreSQL. Architecture en couches stricte : servlet → service → DAO → entité. Trois filtres passent
> avant toute servlet : en-têtes de sécurité, CSRF, authentification et rôle. »

---

## 0:45 – 2:15 · Connexion et administrateur · `admin@emsi.ma` / `Admin@123`

1. **Avant de se connecter**, F12 → *Cookies* : noter la valeur de `JSESSIONID`. Se connecter, la regarder à
   nouveau : **elle a changé**.
   > « Fixation de session : à la connexion, l'ancienne session est détruite et une nouvelle est créée, avec un
   > nouvel identifiant et un nouveau jeton CSRF. Le cookie est HttpOnly et SameSite=Lax. »
2. **Tableau de bord** : effectifs, moyenne par classe (13,07 et 11,62).
   > « Effectif de toutes les classes en une seule requête (GROUP BY). Les moyennes sont calculées avec des
   > Streams : groupingBy par matière, pondération 0,6/0,4 examen/contrôle, puis moyenne pondérée par les
   > coefficients. »
3. *Terminal psql* : `\d utilisateur` puis `\d etudiant`.
   > « Héritage JOINED : `Utilisateur` est abstraite, chaque sous-classe a sa table. L'`id` de `etudiant` est à
   > la fois clé primaire et clé étrangère vers `utilisateur` : c'est le même identifiant. J'ai écarté
   > SINGLE_TABLE (colonnes vides, pas de NOT NULL sur le matricule) et TABLE_PER_CLASS (colonnes dupliquées,
   > email unique impossible à garantir, UNION pour les requêtes polymorphes). »

---

## 2:15 – 3:30 · Règles métier et XSS · toujours admin

1. **Matières → Supprimer** sur JAVA : refus avec le détail
   (« référencée par 2 classe(s), 1 enseignant(s), … note(s) »).
   > « Exception personnalisée `SuppressionImpossibleException`. On ne supprime jamais ce qui a un historique :
   > les comptes sont désactivés, pas supprimés. »
2. **Classes → Programme** de 4IIR-G1 : décocher BDD → refusé (des notes existent).
3. **Étudiants → + Nouvel étudiant** : nom `<script>alert(1)</script>`, mot de passe `abc` → refusé
   (8 caractères, une lettre, un chiffre) ; puis `Secret123` → créé. La liste affiche le texte, **aucune alerte**.
   > « Toutes les données utilisateur passent par `<c:out>`, qui échappe le HTML. En plus, la CSP interdit les
   > scripts inline : même un oubli ne s'exécuterait pas. »
4. Supprimer cet étudiant (il n'a pas d'historique, la suppression est acceptée).

---

## 3:30 – 6:00 · Enseignant et IDOR · `k.alaoui@emsi.ma` / `Prof@123` (2ᵉ navigateur)

1. **Accueil** : 4 cartes (G1 et G2 × JAVA et BDD).
   > « Matières enseignées × classes qui les ont au programme : un `flatMap` sur un Stream. »
2. **4IIR-G1 · JAVA → Notes** : taper `25` pour un étudiant → refusé, rien n'est enregistré, la saisie est
   conservée. Taper `13,5` → enregistré.
   > « `NoteInvalideException`. La saisie est tout ou rien : une seule note invalide et aucune n'est écrite
   > (une seule transaction). »
3. **Onglet Moyennes** : contrôle, examen, moyenne matière, moyenne générale.
4. **IDOR par l'URL** : dans la barre d'adresse, remplacer `matiereId=1` par `matiereId=5` (MATH) → **403**.
   > « L'enseignant connecté vient toujours de la session. La classe et la matière reçues sont revérifiées
   > côté serveur : il n'enseigne pas MATH. La page 403 ne dit pas pourquoi. »
5. **IDOR par un champ caché** : revenir sur Notes G1/JAVA, F12 → *Elements*, changer
   `<input type="hidden" name="matiereId" value="1">` en `value="5"`, taper une note, envoyer → **403**.
   > « Même vérification en écriture. Pareil si on glisse l'id d'un étudiant d'une autre classe : 403 et rien
   > n'est enregistré. »
6. **CSRF** : F12, supprimer le champ caché `_csrf` du formulaire, envoyer → **403**.
   > « Jeton aléatoire par session, vérifié par un filtre sur tout POST. Un site tiers ne peut pas le connaître. »
7. **Absences** : nouvelle absence pour *Amine El Fassi*, motif `=HYPERLINK("http://pirate.example";"Clic")`.

---

## 6:00 – 7:45 · Étudiant et injection CSV · `amine.elfassi@etu.emsi.ma` / `Etudiant@123`

1. **Mon espace** : notes par matière, moyennes, absences (dont celle qui vient d'être saisie).
2. **Exporter mon bulletin (CSV)** → ouvrir dans Excel : accents corrects, nombres avec virgule, et le motif
   apparaît **comme du texte** (`'=HYPERLINK…`), le lien n'est pas actif.
   > « Écrit avec java.io comme au TP : `OutputStreamWriter` en UTF-8 + `BufferedWriter` dans un
   > try-with-resources, directement dans la réponse. BOM UTF-8 et `;` pour Excel français. Une cellule qui
   > commence par = + - @ est préfixée d'une apostrophe : c'est la protection contre l'injection de formule. »
3. **IDOR** : ajouter `?id=19` à l'URL de l'export → on reçoit **son propre** bulletin.
   > « La servlet ne lit aucun paramètre : l'étudiant est celui de la session. »
4. Taper `/admin/tableau-de-bord` → **403** (mauvais rôle).
5. Revenir à l'enseignant et **supprimer l'absence** de démonstration.

---

## 7:45 – 9:00 · Force brute et désactivation

1. **Déconnexion**, puis bouton *Précédent* du navigateur → retour à la connexion (pages en `no-store`).
2. Se connecter **4 fois** en `admin@emsi.ma` avec un mauvais mot de passe, puis immédiatement avec le bon :
   « Trop de tentatives… Réessayez dans 1 seconde(s) ». Attendre, réessayer → connecté.
   > « Délai progressif par email et par IP, plafonné à 30 s. Pas de verrouillage : sinon n'importe qui
   > pourrait bloquer l'administrateur. Au pire il attend 30 s, et un attaquant ne teste plus que 2 mots de
   > passe par minute. »
3. (Si le temps le permet) admin : **désactiver** `amine.elfassi` pendant que sa session est ouverte dans
   l'autre navigateur ; recharger côté étudiant → déconnecté, « Votre compte a été désactivé ». Réactiver.
   > « Le filtre revérifie le compte à chaque requête. Côté enseignant, l'étudiant désactivé disparaît des
   > formulaires mais reste dans les moyennes. »

---

## 9:00 – 10:00 · Tests et conclusion

*Terminal 2 : `Tests run: 111, Failures: 0`.*

> « 111 tests JUnit 5 sur une base H2 en mémoire (unité de persistance séparée `testPU`) : règles de notes,
> moyennes, droits d'accès, IDOR, CSV, limiteur de tentatives avec une horloge injectée. Plus des scripts de
> tests HTTP de bout en bout. Le mot de passe de la base n'est dans aucun fichier : il est lu dans une
> variable d'environnement, et l'application se connecte avec un utilisateur PostgreSQL sans droits
> d'administration. »

---

## Questions probables

| Question | Réponse courte |
|---|---|
| Pourquoi LAZY partout ? | Ne charger que ce qui sert. Quand une vue a besoin d'une association, `JOIN FETCH` la charge dans la même requête (sinon `LazyInitializationException` après fermeture de l'EntityManager). |
| Pourquoi `Set` et pas `List` en `@ManyToMany` ? | Une `List` est un « bag » : un retrait efface et réinsère toute la collection, et deux bags ne se chargent pas ensemble (`MultipleBagFetchException`). |
| Pourquoi `equals` sur l'`id` ? | Le code ou l'email sont modifiables : un `hashCode` qui change casse le `HashSet`. |
| Qui gère les transactions ? | Le service, via `TransactionUtil.executer(em -> ...)` : commit, ou rollback sur exception, et fermeture dans `finally`. |
| `mappedBy` ? | Indique le côté inverse : c'est l'autre entité (propriétaire) qui porte la clé étrangère ou la table de jointure. |
| Pourquoi un DTO et pas l'entité dans la session ? | `UtilisateurConnecte` est immuable et ne contient ni empreinte du mot de passe ni association LAZY. |
| Et si on passe à MySQL ? | Changer la dépendance du pilote et `DB_URL` ; Hibernate détecte le dialecte. |
