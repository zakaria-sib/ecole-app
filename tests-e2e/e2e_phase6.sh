#!/usr/bin/env bash
# Phase 6 : page 500, IDOR enseignant (GET + POST falsifiés), étudiants désactivés, saisie, nettoyage via l'appli.
B=${B:-http://localhost:8081}
T=$(mktemp -d)
# Journal du serveur (sortie de jetty:run redirigée dans un fichier) : sert à vérifier que la trace y est
LOG=${LOG:-jetty.log}
OK=0; KO=0
check() { if [[ "$3" == *"$2"* ]]; then echo "  OK  $1"; OK=$((OK+1)); else echo "  KO  $1  (attendu: $2 | obtenu: ${3:0:250})"; KO=$((KO+1)); fi; }
absent() { if [[ "$3" != *"$2"* ]]; then echo "  OK  $1"; OK=$((OK+1)); else echo "  KO  $1  (trouvé: $2)"; KO=$((KO+1)); fi; }
PSQL="/c/Program Files/PostgreSQL/17/bin/psql.exe"
sql() { PGPASSWORD="$DB_PASSWORD" "$PSQL" -U ecole_app -d ${DB:-ecole_db} -h localhost -tAc "$1"; }

# Session par utilisateur : un fichier de cookies (jar) + son jeton CSRF
login() { # jar email mdp
  curl -s -c $T/$1 -b $T/$1 $B/login -o $T/l.html
  local t=$(grep -o 'name="_csrf" value="[^"]*"' $T/l.html | sed 's/.*value="//; s/"$//')
  curl -s -c $T/$1 -b $T/$1 -o /dev/null --data-urlencode "_csrf=$t" --data-urlencode "email=$2" --data-urlencode "motDePasse=$3" $B/login
  curl -s -b $T/$1 -c $T/$1 $B/ -L | grep -o 'name="_csrf" value="[^"]*"' | head -1 | sed 's/.*value="//; s/"$//' > $T/$1.tok
}
get()  { curl -s -b $T/$1 -c $T/$1 "$B$2"; }                                    # jar chemin
code() { curl -s -o /dev/null -w "%{http_code}" -b $T/$1 -c $T/$1 "$B$2"; }      # jar chemin
post() { local j=$1 u=$2; shift 2                                                # jar chemin données...
  curl -s -b $T/$j -c $T/$j -o $T/post.html -w "%{http_code}" --data-urlencode "_csrf=$(cat $T/$j.tok)" "$@" "$B$u"; }
flash() { get $1 "$2" | tr -d '\n' | grep -o 'role="alert">[^<]*' | head -1 | sed 's/role="alert">//; s/^ *//'; }

id_mail()   { sql "SELECT id FROM utilisateur WHERE email='$1'"; }
id_classe() { sql "SELECT id FROM classe WHERE nom='$1'"; }
id_mat()    { sql "SELECT id FROM matiere WHERE code='$1'"; }
G1=$(id_classe 4IIR-G1); G2=$(id_classe 4IIR-G2)
JAVA=$(id_mat JAVA); BDD=$(id_mat BDD); MATH=$(id_mat MATH); SEC=$(id_mat SEC); RES=$(id_mat RES)
S1=$(sql "SELECT e.id FROM etudiant e JOIN utilisateur u ON u.id=e.id WHERE e.classe_id=$G1 ORDER BY u.nom LIMIT 1")
S2=$(sql "SELECT e.id FROM etudiant e JOIN utilisateur u ON u.id=e.id WHERE e.classe_id=$G1 ORDER BY u.nom OFFSET 1 LIMIT 1")
SG2=$(sql "SELECT e.id FROM etudiant e JOIN utilisateur u ON u.id=e.id WHERE e.classe_id=$G2 ORDER BY u.nom LIMIT 1")
ETAT0=$(sql "SELECT (SELECT count(*) FROM note)||'|'||(SELECT count(*) FROM absence)||'|'||(SELECT md5(string_agg(id||':'||valeur||':'||date_saisie, ',' ORDER BY id)) FROM note)")

login adm admin@emsi.ma 'Admin@123'
login ala k.alaoui@emsi.ma 'Prof@123'
login idr y.idrissi@emsi.ma 'Prof@123'
login etu amine.elfassi@etu.emsi.ma 'Etudiant@123'

echo "== 1. Page 500 (exception imprévue simulée par /dev/panne, servlet de test)"
check "Anonyme : /dev/panne protégé par AuthFilter -> 302" "302" "$(curl -s -o /dev/null -w '%{http_code}' $B/dev/panne)"
R=$(curl -s -b $T/adm -w '\nHTTP=%{http_code}' $B/dev/panne)
check "Connecté : statut 500" "HTTP=500" "$R"
check "  page générique « Erreur interne »" "Erreur interne" "$R"
for fuite in MARQUEUR IllegalStateException Exception "at ma.emsi" "jdbc:" "password" "PanneServlet" ".java:" "jetty" "Jetty"; do
  absent "  aucune fuite : « $fuite »" "$fuite" "$R"; done
[ -f "$LOG" ] && check "  la trace complète est bien dans le journal serveur ($LOG)" "MARQUEUR-SECRET-7f3a" "$(grep -a 'MARQUEUR-SECRET-7f3a' "$LOG" | head -1)"
R=$(curl -s -b $T/ala -w '\nHTTP=%{http_code}' "$B/enseignant/notes?classeId=$G1&matiereId=$JAVA&type=PIRATE")
check "Paramètre invalide (type=PIRATE) -> 400 générique, pas 500" "HTTP=400" "$R"
absent "  sans message technique" "IllegalArgument" "$R"

echo "== 2. Accès par rôle"
check "Étudiant -> /enseignant/accueil : 403" "403" "$(code etu /enseignant/accueil)"
check "Admin -> /enseignant/notes : 403" "403" "$(code adm "/enseignant/notes?classeId=$G1&matiereId=$JAVA")"
check "/enseignant -> redirection vers l'accueil" "302" "$(code ala /enseignant)"

echo "== 3. Pages de l'enseignant (k.alaoui : JAVA, BDD)"
P=$(get ala /enseignant/accueil)
check "Accueil : 4 couples (G1, G2) x (BDD, JAVA)" "4" "$(echo "$P" | grep -c 'Notes</a>')"
absent "  pas de MATH" ">MATH<" "$P"
P=$(get idr /enseignant/accueil)
check "Accueil y.idrissi : 1 couple (4IIR-G2 MATH)" "1" "$(echo "$P" | grep -c 'Notes</a>')"
check "Notes G1/JAVA : 8 cases (étudiants actifs)" "8" "$(get ala "/enseignant/notes?classeId=$G1&matiereId=$JAVA" | grep -c 'name="note_')"
check "Moyennes G1/JAVA : 200" "200" "$(code ala "/enseignant/moyennes?classeId=$G1&matiereId=$JAVA")"
check "Absences G1/BDD : 200" "200" "$(code ala "/enseignant/absences?classeId=$G1&matiereId=$BDD")"

echo "== 4. IDOR en lecture (URL modifiée à la main)"
check "k.alaoui -> notes G2/MATH (pas sa matière) : 403" "403" "$(code ala "/enseignant/notes?classeId=$G2&matiereId=$MATH")"
check "k.alaoui -> notes G1/SEC : 403" "403" "$(code ala "/enseignant/notes?classeId=$G1&matiereId=$SEC")"
check "k.alaoui -> moyennes G2/MATH : 403" "403" "$(code ala "/enseignant/moyennes?classeId=$G2&matiereId=$MATH")"
check "k.alaoui -> absences G1/RES : 403" "403" "$(code ala "/enseignant/absences?classeId=$G1&matiereId=$RES")"
check "y.idrissi -> notes G1/JAVA : 403" "403" "$(code idr "/enseignant/notes?classeId=$G1&matiereId=$JAVA")"
check "y.idrissi -> moyennes G2/JAVA : 403" "403" "$(code idr "/enseignant/moyennes?classeId=$G2&matiereId=$JAVA")"
check "y.idrissi -> notes G1/MATH (MATH hors programme G1) : 403" "403" "$(code idr "/enseignant/notes?classeId=$G1&matiereId=$MATH")"
check "y.idrissi -> notes G2/MATH (légitime) : 200" "200" "$(code idr "/enseignant/notes?classeId=$G2&matiereId=$MATH")"
R=$(get ala "/enseignant/notes?classeId=$G2&matiereId=$MATH")
check "  page 403 générique" "Accès refusé" "$R"
absent "  sans le message métier détaillé" "enseignez pas" "$R"
check "classeId absent -> 404" "404" "$(code ala "/enseignant/notes?matiereId=$JAVA")"
check "classeId=abc -> 404" "404" "$(code ala "/enseignant/notes?classeId=abc&matiereId=$JAVA")"
check "classeId=999999 -> 404" "404" "$(code ala "/enseignant/notes?classeId=999999&matiereId=$JAVA")"

echo "== 5. IDOR en écriture (POST avec champs cachés modifiés)"
check "k.alaoui POST notes G2/MATH -> 403" "403" "$(post ala /enseignant/notes --data-urlencode classeId=$G2 --data-urlencode matiereId=$MATH --data-urlencode type=EXAMEN --data-urlencode note_$SG2=20)"
check "y.idrissi POST notes G1/JAVA -> 403" "403" "$(post idr /enseignant/notes --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode type=EXAMEN --data-urlencode note_$S1=20)"
check "k.alaoui POST notes G1/JAVA + étudiant de G2 glissé -> 403" "403" "$(post ala /enseignant/notes --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode type=EXAMEN --data-urlencode note_$S1=20 --data-urlencode note_$SG2=20)"
check "k.alaoui POST champ note_abc -> 404" "404" "$(post ala /enseignant/notes --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode type=EXAMEN --data-urlencode note_abc=12)"
check "k.alaoui POST absence G1/JAVA pour un étudiant de G2 -> 403" "403" "$(post ala /enseignant/absences --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode etudiantId=$SG2 --data-urlencode date=$(date +%F))"
check "y.idrissi POST absence G2/JAVA -> 403" "403" "$(post idr /enseignant/absences --data-urlencode classeId=$G2 --data-urlencode matiereId=$JAVA --data-urlencode etudiantId=$SG2 --data-urlencode date=$(date +%F))"
AUTRE=$(sql "SELECT a.id FROM absence a JOIN matiere m ON m.id=a.matiere_id WHERE m.code NOT IN ('JAVA','BDD') ORDER BY a.id LIMIT 1")
AUTRE_ETAT=$(sql "SELECT justifiee FROM absence WHERE id=$AUTRE")
check "k.alaoui justifie l'absence $AUTRE d'un collègue (id deviné) -> 403" "403" "$(post ala /enseignant/absences/justification --data-urlencode id=$AUTRE --data-urlencode justifiee=true --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA)"
check "k.alaoui supprime l'absence $AUTRE d'un collègue -> 403" "403" "$(post ala /enseignant/absences/supprimer --data-urlencode id=$AUTRE --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA)"
check "  absence $AUTRE intacte (existe, justifiee=$AUTRE_ETAT)" "$AUTRE_ETAT" "$(sql "SELECT justifiee FROM absence WHERE id=$AUTRE")"
absent "  pas de message flash révélant la raison" "enseignez pas" "$(get ala /enseignant/accueil)"
check "POST notes sans jeton CSRF -> 403" "403" "$(curl -s -o /dev/null -w '%{http_code}' -b $T/ala --data "classeId=$G1&matiereId=$JAVA&type=EXAMEN&note_$S1=20" $B/enseignant/notes)"
check "  aucune écriture : notes et absences strictement identiques" "$ETAT0" "$(sql "SELECT (SELECT count(*) FROM note)||'|'||(SELECT count(*) FROM absence)||'|'||(SELECT md5(string_agg(id||':'||valeur||':'||date_saisie, ',' ORDER BY id)) FROM note)")"

echo "== 6. Saisie légitime + validation"
V0=$(sql "SELECT valeur FROM note WHERE etudiant_id=$S1 AND matiere_id=$JAVA AND type_note='CONTROLE'")
echo "     note d'origine S1/JAVA/CONTROLE = $V0"
check "Note 25 -> formulaire ré-affiché (200)" "200" "$(post ala /enseignant/notes --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode type=CONTROLE --data-urlencode note_$S1=25)"
check "  message + « Aucune note n'a été enregistrée » (apostrophe échappée par c:out)" "Aucune note n&#039;a été enregistrée." "$(cat $T/post.html)"
check "  valeur tapée conservée" 'value="25"' "$(cat $T/post.html)"
post ala /enseignant/notes --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode type=CONTROLE --data-urlencode 'note_'$S1'=<b>x' >/dev/null
check "Note « <b>x » -> erreur, saisie échappée" 'value="&lt;b&gt;x"' "$(cat $T/post.html)"
check "  base inchangée" "$V0" "$(sql "SELECT valeur FROM note WHERE etudiant_id=$S1 AND matiere_id=$JAVA AND type_note='CONTROLE'")"
check "Note 13,5 (virgule) -> 302" "302" "$(post ala /enseignant/notes --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode type=CONTROLE --data-urlencode note_$S1=13,5)"
check "  flash" "1 note(s) enregistrée(s)." "$(flash ala "/enseignant/notes?classeId=$G1&matiereId=$JAVA&type=CONTROLE")"
check "  en base : 13.5" "13.5" "$(sql "SELECT valeur FROM note WHERE etudiant_id=$S1 AND matiere_id=$JAVA AND type_note='CONTROLE'")"
check "  pré-remplie au format français" 'value="13,5"' "$(get ala "/enseignant/notes?classeId=$G1&matiereId=$JAVA&type=CONTROLE")"
post ala /enseignant/notes --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode type=CONTROLE --data-urlencode note_$S1=$V0 >/dev/null
check "  valeur d'origine restaurée via l'appli" "$V0" "$(sql "SELECT valeur FROM note WHERE etudiant_id=$S1 AND matiere_id=$JAVA AND type_note='CONTROLE'")"
check "Absence future -> erreur" "ne peut pas être dans le futur" "$(post ala /enseignant/absences --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode etudiantId=$S1 --data-urlencode date=2099-01-01 >/dev/null; cat $T/post.html)"
check "Absence légitime (motif avec <script>) -> 302" "302" "$(post ala /enseignant/absences --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode etudiantId=$S1 --data-urlencode date=$(date +%F) --data-urlencode 'motif=<script>alert(1)</script>')"
check "  motif échappé dans l'historique" "&lt;script&gt;alert(1)&lt;/script&gt;" "$(get ala "/enseignant/absences?classeId=$G1&matiereId=$JAVA")"
ABS=$(sql "SELECT max(id) FROM absence WHERE etudiant_id=$S1")
post ala /enseignant/absences/justification --data-urlencode id=$ABS --data-urlencode justifiee=true --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA >/dev/null
check "  justifiée" "t" "$(sql "SELECT justifiee FROM absence WHERE id=$ABS")"
post ala /enseignant/absences/supprimer --data-urlencode id=$ABS --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA >/dev/null
check "  supprimée via l'appli" "0" "$(sql "SELECT count(*) FROM absence WHERE id=$ABS")"

echo "== 7. Étudiant désactivé : masqué des saisies, gardé dans moyennes et historique"
moy() { get ala "/enseignant/moyennes?classeId=$G1&matiereId=$JAVA" | tr -d '\n' | grep -oE 'display-6"> *[0-9]+,[0-9]{2}' | grep -oE '[0-9]+,[0-9]{2}' | tr '\n' ' '; }
MOY_AVANT=$(moy); echo "     moyennes G1/JAVA avant : $MOY_AVANT"
[ -n "$MOY_AVANT" ] || { echo "  KO  moyennes non lues"; KO=$((KO+1)); }
TB_AVANT=$(get adm /admin/tableau-de-bord | grep -oE '[0-9]{1,2},[0-9]{2}' | tr '\n' ' ')
post adm /admin/etudiants/desactiver --data-urlencode id=$S2 >/dev/null
check "S2 désactivé (admin)" "f" "$(sql "SELECT actif FROM utilisateur WHERE id=$S2")"
P=$(get ala "/enseignant/notes?classeId=$G1&matiereId=$JAVA")
check "Formulaire de notes : 7 cases" "7" "$(echo "$P" | grep -c 'name="note_')"
absent "  pas de case pour S2" "name=\"note_$S2\"" "$P"
absent "Formulaire d'absence : S2 absent de la liste" "<option value=\"$S2\"" "$(get ala "/enseignant/absences?classeId=$G1&matiereId=$JAVA")"
P=$(get ala "/enseignant/moyennes?classeId=$G1&matiereId=$JAVA")
check "Moyennes : S2 toujours listé avec badge" "désactivé" "$P"
check "  moyennes de la classe inchangées ($MOY_AVANT)" "$MOY_AVANT" "$(moy)"
check "Tableau de bord admin inchangé ($TB_AVANT)" "$TB_AVANT" "$(get adm /admin/tableau-de-bord | grep -oE '[0-9]{1,2},[0-9]{2}' | tr '\n' ' ')"
check "POST falsifié : note pour S2 -> 403" "403" "$(post ala /enseignant/notes --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode type=EXAMEN --data-urlencode note_$S2=20)"
check "POST falsifié : absence pour S2 -> 403" "403" "$(post ala /enseignant/absences --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode etudiantId=$S2 --data-urlencode date=$(date +%F))"
post adm /admin/etudiants/reactiver --data-urlencode id=$S2 >/dev/null
check "S2 réactivé -> 8 cases" "8" "$(get ala "/enseignant/notes?classeId=$G1&matiereId=$JAVA" | grep -c 'name="note_')"

echo "== 8. État final"
check "Notes 105, absences 6, 0 compte désactivé" "105|6|0" "$(sql "SELECT (SELECT count(*) FROM note)||'|'||(SELECT count(*) FROM absence)||'|'||(SELECT count(*) FROM utilisateur WHERE NOT actif)")"
echo "RESULTAT: $OK OK, $KO KO"
