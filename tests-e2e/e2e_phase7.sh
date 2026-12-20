#!/usr/bin/env bash
# Phase 7 : espace étudiant, export CSV (en-têtes, BOM, format FR, injection de formule), IDOR.
B=${B:-http://localhost:8081}
T=$(mktemp -d)
OK=0; KO=0
check() { if [[ "$3" == *"$2"* ]]; then echo "  OK  $1"; OK=$((OK+1)); else echo "  KO  $1  (attendu: $2 | obtenu: ${3:0:300})"; KO=$((KO+1)); fi; }
absent() { if [[ "$3" != *"$2"* ]]; then echo "  OK  $1"; OK=$((OK+1)); else echo "  KO  $1  (trouvé: $2)"; KO=$((KO+1)); fi; }
PSQL="/c/Program Files/PostgreSQL/17/bin/psql.exe"
sql() { PGPASSWORD="$DB_PASSWORD" "$PSQL" -U ecole_app -d ${DB:-ecole_db} -h localhost -tAc "$1"; }
login() {
  curl -s -c $T/$1 -b $T/$1 $B/login -o $T/l.html
  local t=$(grep -o 'name="_csrf" value="[^"]*"' $T/l.html | sed 's/.*value="//; s/"$//')
  curl -s -c $T/$1 -b $T/$1 -o /dev/null --data-urlencode "_csrf=$t" --data-urlencode "email=$2" --data-urlencode "motDePasse=$3" $B/login
  curl -s -b $T/$1 -c $T/$1 $B/ -L | grep -o 'name="_csrf" value="[^"]*"' | head -1 | sed 's/.*value="//; s/"$//' > $T/$1.tok
}
get()  { curl -s -b $T/$1 -c $T/$1 "$B$2"; }
code() { curl -s -o /dev/null -w "%{http_code}" -b $T/$1 -c $T/$1 "$B$2"; }
post() { local j=$1 u=$2; shift 2
  curl -s -b $T/$j -c $T/$j -o $T/post.html -w "%{http_code}" --data-urlencode "_csrf=$(cat $T/$j.tok)" "$@" "$B$u"; }
csv()  { curl -s -b $T/$1 -c $T/$1 -D $T/$1.h -o $T/$2 "$B$3"; }   # jar fichier chemin (en-têtes dans jar.h)
hdr()  { grep -i "^$2:" $T/$1.h | tr -d '\r'; }

EA=amine.elfassi@etu.emsi.ma
IDA=$(sql "SELECT id FROM utilisateur WHERE email='$EA'"); MATA=$(sql "SELECT matricule FROM etudiant WHERE id=$IDA")
IDB=$(sql "SELECT e.id FROM etudiant e WHERE e.id<>$IDA ORDER BY e.id DESC LIMIT 1")
EB=$(sql "SELECT email FROM utilisateur WHERE id=$IDB"); MATB=$(sql "SELECT matricule FROM etudiant WHERE id=$IDB")
ETAT0="19|105|6"
login etu $EA 'Etudiant@123'
login etb $EB 'Etudiant@123'
login adm admin@emsi.ma 'Admin@123'
login ala k.alaoui@emsi.ma 'Prof@123'

echo "== 1. Accès"
check "Anonyme -> /etudiant/bulletin.csv : redirection login" "302" "$(curl -s -o /dev/null -w '%{http_code}' $B/etudiant/bulletin.csv)"
check "Enseignant -> bulletin.csv : 403" "403" "$(code ala /etudiant/bulletin.csv)"
check "Admin -> bulletin.csv : 403" "403" "$(code adm /etudiant/bulletin.csv)"
check "/etudiant -> redirection accueil" "302" "$(code etu /etudiant)"
P=$(get etu /etudiant/accueil)
check "Accueil : matricule $MATA" "$MATA" "$P"
check "  bouton d'export" "Exporter mon bulletin (CSV)" "$P"
MOY_PAGE=$(echo "$P" | tr -d '\n' | grep -oE 'display-6"> *[0-9]+,[0-9]{2}' | grep -oE '[0-9]+,[0-9]{2}' | head -1)
echo "     moyenne générale affichée : $MOY_PAGE"

echo "== 2. Téléchargement : en-têtes"
csv etu a.csv /etudiant/bulletin.csv
check "Statut 200" "200" "$(head -1 $T/etu.h)"
check "Content-Type text/csv UTF-8" "text/csv;charset=utf-8" "$(hdr etu Content-Type | tr 'A-Z' 'a-z' | tr -d ' ')"
check "Content-Disposition attachment + nom sûr" "attachment; filename=\"bulletin_$MATA.csv\"" "$(hdr etu Content-Disposition)"
check "Cache-Control: no-store" "no-store" "$(hdr etu Cache-Control)"
check "X-Content-Type-Options: nosniff" "nosniff" "$(hdr etu X-Content-Type-Options)"

echo "== 3. Contenu : format Excel français"
check "BOM UTF-8 (EF BB BF) en tête" "efbbbf" "$(head -c 3 $T/a.csv | od -An -tx1 | tr -d ' \n')"
check "Accents en UTF-8 valide" "Étudiant" "$(cat $T/a.csv)"
check "Fins de ligne CRLF" "0d0a" "$(head -2 $T/a.csv | od -An -tx1 | tr -d ' \n')"
check "Séparateur ';' (ligne d'en-tête)" "Code;Matière;Coefficient;Contrôle;Examen;Moyenne" "$(cat $T/a.csv)"
absent "Aucun nombre au point décimal" "MATCH" "$(grep -qE ';[0-9]+\.[0-9]' $T/a.csv && echo MATCH)"
MOY_CSV=$(grep -a '^Moyenne générale' $T/a.csv | tr -d '\r' | awk -F';' '{print $6}')
check "Moyenne générale CSV = page ($MOY_PAGE)" "$MOY_PAGE" "$MOY_CSV"
MOY_SQL=$(sql "WITH mm AS (SELECT n.matiere_id, CASE WHEN count(DISTINCT n.type_note)=2 THEN 0.6*avg(n.valeur) FILTER (WHERE n.type_note='EXAMEN')+0.4*avg(n.valeur) FILTER (WHERE n.type_note='CONTROLE') ELSE avg(n.valeur) END moy FROM note n WHERE n.etudiant_id=$IDA GROUP BY n.matiere_id) SELECT replace(to_char(round((sum(mm.moy*m.coefficient)/sum(m.coefficient))::numeric,2),'FM90.00'),'.',',') FROM mm JOIN matiere m ON m.id=mm.matiere_id")
check "  = recalcul indépendant en SQL ($MOY_SQL)" "$MOY_SQL" "$MOY_CSV"
NB_ABS=$(sql "SELECT count(*) FROM absence WHERE etudiant_id=$IDA")
check "Absences : $NB_ABS" "Absences;$NB_ABS;" "$(cat $T/a.csv)"

echo "== 4. IDOR : l'id vient de la session, les paramètres sont ignorés"
for q in "?id=$IDB" "?etudiantId=$IDB" "?matricule=$MATB" "?id=$IDB&etudiantId=$IDB"; do
  csv etu x.csv "/etudiant/bulletin.csv$q"
  check "bulletin.csv$q -> fichier identique au sien" "$(md5sum < $T/a.csv)" "$(md5sum < $T/x.csv)"
  absent "  ne contient pas le matricule $MATB" "$MATB" "$(cat $T/x.csv; hdr etu Content-Disposition)"
done
check "Accueil?id=$IDB -> toujours son propre bulletin" "$MATA" "$(get etu "/etudiant/accueil?id=$IDB")"
csv etb b.csv /etudiant/bulletin.csv
check "L'autre étudiant obtient le sien (bulletin_$MATB.csv)" "bulletin_$MATB.csv" "$(hdr etb Content-Disposition)"
absent "  sans le matricule de $MATA" "$MATA" "$(cat $T/b.csv)"

echo "== 5. Injection de formule avec de vraies données (étudiant temporaire)"
G1=$(sql "SELECT id FROM classe WHERE nom='4IIR-G1'"); JAVA=$(sql "SELECT id FROM matiere WHERE code='JAVA'")
check "Admin crée l'étudiant piégé" "302" "$(post adm /admin/etudiants/enregistrer --data-urlencode 'nom==HYPERLINK("http://pirate.example";"Clic")' --data-urlencode 'prenom=+33;cmd' --data-urlencode email=e2e.csv@test.ma --data-urlencode 'matricule=../E2E"x;y' --data-urlencode classeId=$G1 --data-urlencode motDePasse=Secret123)"
IDP=$(sql "SELECT id FROM utilisateur WHERE email='e2e.csv@test.ma'")
check "Enseignant : absence avec motif piégé" "302" "$(post ala /enseignant/absences --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA --data-urlencode etudiantId=$IDP --data-urlencode date=$(date +%F) --data-urlencode 'motif=-2+3;"x"')"
login pie e2e.csv@test.ma Secret123
csv pie p.csv /etudiant/bulletin.csv
check "Nom de fichier assaini (matricule ../E2E\"x;y)" 'filename="bulletin____E2E_x_y.csv"' "$(hdr pie Content-Disposition)"
check "Nom : =HYPERLINK neutralisé et entre guillemets" "\"'=HYPERLINK(\"\"http://pirate.example\"\";\"\"Clic\"\")\"" "$(cat $T/p.csv)"
check "Prénom : +33;cmd neutralisé" "\"'+33;cmd\"" "$(cat $T/p.csv)"
check "Motif : -2+3;\"x\" neutralisé" "\"'-2+3;\"\"x\"\"\"" "$(cat $T/p.csv)"
check "Matricule : guillemet et ';' échappés" "\"../E2E\"\"x;y\"" "$(cat $T/p.csv)"
check "Page HTML : nom échappé" "=HYPERLINK(&#034;http://pirate.example&#034;;&#034;Clic&#034;)" "$(get pie /etudiant/accueil)"
echo "     extrait du fichier :"; grep -a -E "Étudiant|Matricule|^[0-9]{2}/" $T/p.csv | sed 's/^/       /'

echo "== 6. Nettoyage via l'application"
ABS=$(sql "SELECT id FROM absence WHERE etudiant_id=$IDP")
post ala /enseignant/absences/supprimer --data-urlencode id=$ABS --data-urlencode classeId=$G1 --data-urlencode matiereId=$JAVA >/dev/null
check "Absence supprimée (enseignant)" "0" "$(sql "SELECT count(*) FROM absence WHERE etudiant_id=$IDP")"
check "Étudiant piégé supprimé (admin, sans historique)" "302" "$(post adm /admin/etudiants/supprimer --data-urlencode id=$IDP)"
check "État final : utilisateurs|notes|absences = $ETAT0" "$ETAT0" "$(sql "SELECT (SELECT count(*) FROM utilisateur)||'|'||(SELECT count(*) FROM note)||'|'||(SELECT count(*) FROM absence)")"
echo "RESULTAT: $OK OK, $KO KO"
