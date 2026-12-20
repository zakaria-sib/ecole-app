#!/usr/bin/env bash
# Vérifications de bout en bout de la phase 5 (admin). Crée des données "E2E" puis les supprime via l'application.
B=${B:-http://localhost:8080}
T=$(mktemp -d); J=$T/admin
OK=0; KO=0
check() { if [[ "$3" == *"$2"* ]]; then echo "  OK  $1"; OK=$((OK+1)); else echo "  KO  $1  (attendu: $2 | obtenu: ${3:0:300})"; KO=$((KO+1)); fi; }
code() { curl -s -o /dev/null -w "%{http_code} %{redirect_url}" -b $J -c $J "$@"; }
page() { curl -s -b $J -c $J "$@"; }
jeton() { page "$B/admin/tableau-de-bord" | grep -o 'name="_csrf" value="[^"]*"' | head -1 | sed 's/.*value="//; s/"$//'; }
post() { local url=$1; shift; curl -s -b $J -c $J -o $T/post.html -w "%{http_code} %{redirect_url}" --data-urlencode "_csrf=$TOK" "$@" "$B$url"; }
flash() { page "$B$1" | tr -d '\n' | grep -o 'role="alert">[^<]*' | head -1 | sed 's/role="alert">//; s/^ *//'; }
PSQL="/c/Program Files/PostgreSQL/17/bin/psql.exe"
sql() { PGPASSWORD="$DB_PASSWORD" "$PSQL" -U ecole_app -d ${DB:-ecole_db} -h localhost -tAc "$1"; }

curl -s -c $J -b $J $B/login -o $T/l.html
TOK0=$(grep -o 'name="_csrf" value="[^"]*"' $T/l.html | sed 's/.*value="//; s/"$//')
curl -s -c $J -b $J -o /dev/null --data-urlencode "_csrf=$TOK0" --data-urlencode email=admin@emsi.ma --data-urlencode 'motDePasse=Admin@123' $B/login
TOK=$(jeton)

echo "== Tableau de bord et listes"
P=$(page $B/admin/tableau-de-bord)
check "Compteur étudiants 15" '<div class="display-6">15</div>' "$P"
check "Compteur enseignants 3" '<div class="display-6">3</div>' "$P"
check "Moyenne 4IIR-G1 affichée (format français)" "4IIR-G1" "$P"
check "  avec virgule décimale" "$(echo "$P" | grep -oE '[0-9]+,[0-9]{2}' | head -1)" "$(echo "$P" | grep -oE '[0-9]+,[0-9]{2}' | head -1)"
echo "     moyennes: $(echo "$P" | grep -oE '[0-9]{1,2},[0-9]{2}' | tr '\n' ' ')"
for p in etudiants enseignants classes matieres; do check "GET /admin/$p -> 200" "200" "$(code $B/admin/$p)"; done
G1=$(sql "SELECT id FROM classe WHERE nom='4IIR-G1'")
check "Filtre classe G1 -> 8 étudiants" '>8</span>' "$(page "$B/admin/etudiants?classeId=$G1")"
check "Étudiant sans id -> 404" "404" "$(code "$B/admin/etudiants/modifier")"
check "Étudiant id=abc -> 404" "404" "$(code "$B/admin/etudiants/modifier?id=abc")"
check "Étudiant id=999999 -> 404" "404" "$(code "$B/admin/etudiants/modifier?id=999999")"
check "Action inconnue -> 404" "404" "$(code "$B/admin/classes/nimportequoi")"

echo "== Matières"
check "POST sans jeton CSRF -> 403" "403" "$(curl -s -o /dev/null -w '%{http_code}' -b $J --data 'code=X&nom=X&coefficient=1' $B/admin/matieres/enregistrer)"
R=$(post /admin/matieres/enregistrer --data-urlencode code=e2e1 --data-urlencode 'nom=Test <b>gras</b>' --data-urlencode coefficient=abc)
check "Coefficient non numérique -> formulaire ré-affiché (200)" "200" "$R"
check "  message d'erreur" "« Coefficient » doit être un nombre." "$(cat $T/post.html)"
check "  saisie conservée et échappée" 'value="Test &lt;b&gt;gras&lt;/b&gt;"' "$(cat $T/post.html)"
check "Création matière E2E1 (coef 1,5)" "302 $B/admin/matieres" "$(post /admin/matieres/enregistrer --data-urlencode code=e2e1 --data-urlencode 'nom=Test <b>gras</b>' --data-urlencode coefficient=1,5)"
check "  flash succès" "Matière créée." "$(flash /admin/matieres)"
check "  nom échappé dans la liste" "Test &lt;b&gt;gras&lt;/b&gt;" "$(page $B/admin/matieres)"
check "Code en double -> erreur" "Le code « E2E1 » est déjà utilisé." "$(post /admin/matieres/enregistrer --data-urlencode code=E2E1 --data-urlencode nom=X --data-urlencode coefficient=1 >/dev/null; cat $T/post.html)"
MJAVA=$(sql "SELECT id FROM matiere WHERE code='JAVA'")
post /admin/matieres/supprimer --data-urlencode id=$MJAVA >/dev/null
check "Supprimer JAVA -> refusé avec détail" "Impossible de supprimer la matière JAVA : elle est référencée par 2 classe(s), 1 enseignant(s)" "$(flash /admin/matieres)"

echo "== Classes"
check "Création classe E2E-TMP" "302 $B/admin/classes" "$(post /admin/classes/enregistrer --data-urlencode nom=E2E-TMP --data-urlencode niveau=Test)"
CTMP=$(sql "SELECT id FROM classe WHERE nom='E2E-TMP'"); ME2E=$(sql "SELECT id FROM matiere WHERE code='E2E1'")
check "Programme : E2E1 + JAVA" "302" "$(post /admin/classes/matieres --data-urlencode id=$CTMP --data-urlencode matiereIds=$ME2E --data-urlencode matiereIds=$MJAVA)"
check "  en base : 2 matières" "2" "$(sql "SELECT count(*) FROM classe_matiere WHERE classe_id=$CTMP")"
post /admin/classes/matieres --data-urlencode id=$G1 --data-urlencode matiereIds=$MJAVA >/dev/null
check "Retirer BDD/RES/SEC notées de 4IIR-G1 -> refusé" "Impossible de retirer" "$(flash /admin/classes)"
check "  programme G1 inchangé (4 matières)" "4" "$(sql "SELECT count(*) FROM classe_matiere WHERE classe_id=$G1")"
post /admin/classes/supprimer --data-urlencode id=$G1 >/dev/null
check "Supprimer 4IIR-G1 -> refusé (8 étudiants)" "elle contient 8 étudiant(s)" "$(flash /admin/classes)"
check "Nom de classe en double -> erreur" "existe déjà" "$(post /admin/classes/enregistrer --data-urlencode nom=4IIR-G1 >/dev/null; cat $T/post.html)"

echo "== Étudiants"
check "Création étudiant (mot de passe faible) -> erreur" "au moins 8 caractères" "$(post /admin/etudiants/enregistrer --data-urlencode nom=E2E --data-urlencode prenom=Faible --data-urlencode email=e2e.faible@test.ma --data-urlencode matricule=E2E01 --data-urlencode motDePasse=abc >/dev/null; cat $T/post.html)"
check "  mot de passe jamais ré-affiché" "0" "$(grep -c 'value="abc"' $T/post.html)"
check "Création étudiant E2E dans E2E-TMP" "302 $B/admin/etudiants" "$(post /admin/etudiants/enregistrer --data-urlencode 'nom=<script>x</script>' --data-urlencode prenom=Test --data-urlencode email=E2E.Test@Test.ma --data-urlencode matricule=E2E01 --data-urlencode dateNaissance=2004-03-15 --data-urlencode classeId=$CTMP --data-urlencode motDePasse=Secret123)"
check "  nom échappé dans la liste" "&lt;script&gt;x&lt;/script&gt;" "$(page $B/admin/etudiants)"
check "  email normalisé en base" "e2e.test@test.ma" "$(sql "SELECT email FROM utilisateur WHERE email ILIKE 'e2e.test@test.ma'")"
ETMP=$(sql "SELECT id FROM utilisateur WHERE email='e2e.test@test.ma'")
post /admin/etudiants/desactiver --data-urlencode id=$ETMP >/dev/null
check "Désactivation" "f" "$(sql "SELECT actif FROM utilisateur WHERE id=$ETMP")"
post /admin/etudiants/reactiver --data-urlencode id=$ETMP >/dev/null
check "Réactivation" "t" "$(sql "SELECT actif FROM utilisateur WHERE id=$ETMP")"
AMINE=$(sql "SELECT id FROM utilisateur WHERE email='amine.elfassi@etu.emsi.ma'")
post /admin/etudiants/supprimer --data-urlencode id=$AMINE >/dev/null
check "Supprimer Amine (notes) -> refusé" "Désactivez son compte à la place." "$(flash /admin/etudiants)"
post /admin/classes/supprimer --data-urlencode id=$CTMP >/dev/null
check "Supprimer E2E-TMP avec 1 étudiant -> refusé" "1 étudiant(s)" "$(flash /admin/classes)"

echo "== Enseignants"
ALAOUI=$(sql "SELECT id FROM utilisateur WHERE email='k.alaoui@emsi.ma'")
post /admin/enseignants/supprimer --data-urlencode id=$ALAOUI >/dev/null
check "Supprimer Alaoui (notes saisies) -> refusé" "il a saisi" "$(flash /admin/enseignants)"
check "Formulaire matières d'Alaoui : JAVA et BDD cochées" "2" "$(page "$B/admin/enseignants/matieres?id=$ALAOUI" | grep -c 'checked')"

echo "== Nettoyage via l'application"
post /admin/etudiants/supprimer --data-urlencode id=$ETMP >/dev/null
check "Supprimer étudiant E2E (sans historique)" "Étudiant supprimé définitivement." "$(flash /admin/etudiants)"
post /admin/classes/supprimer --data-urlencode id=$CTMP >/dev/null
check "Supprimer classe E2E-TMP (vide)" "Classe supprimée." "$(flash /admin/classes)"
post /admin/matieres/supprimer --data-urlencode id=$ME2E >/dev/null
check "Supprimer matière E2E1 (plus référencée)" "Matière supprimée." "$(flash /admin/matieres)"
check "Base revenue à l'état initial (19 utilisateurs, 2 classes, 5 matières, 105 notes)" "19|2|5|105|8" \
  "$(sql "SELECT (SELECT count(*) FROM utilisateur)||'|'||(SELECT count(*) FROM classe)||'|'||(SELECT count(*) FROM matiere)||'|'||(SELECT count(*) FROM note)||'|'||(SELECT count(*) FROM classe_matiere)")"
check "Aucun compte désactivé" "0" "$(sql "SELECT count(*) FROM utilisateur WHERE NOT actif")"

echo "RESULTAT: $OK OK, $KO KO"
