#!/usr/bin/env bash
# Phase 8 : dates françaises, anti force brute (délai par email ET par IP, sans verrouillage).
# À lancer EN DERNIER (ou après redémarrage) : il fait monter le compteur d'échecs de l'IP locale.
B=${B:-http://localhost:8081}
T=$(mktemp -d); OK=0; KO=0
check() { if [[ "$3" == *"$2"* ]]; then echo "  OK  $1"; OK=$((OK+1)); else echo "  KO  $1  (attendu: $2 | obtenu: ${3:0:200})"; KO=$((KO+1)); fi; }
absent() { if [[ "$3" != *"$2"* ]]; then echo "  OK  $1"; OK=$((OK+1)); else echo "  KO  $1  (trouvé: $2)"; KO=$((KO+1)); fi; }
# Une tentative = nouvelle session (jeton CSRF frais) ; renvoie "code|Retry-After|message"
tentative() {
  local j=$T/j$RANDOM; curl -s -c $j -b $j $B/login -o $T/l.html
  local t=$(grep -o 'name="_csrf" value="[^"]*"' $T/l.html | sed 's/.*value="//; s/"$//')
  curl -s -c $j -b $j -D $T/h -o $T/r.html -w "%{http_code}" --data-urlencode "_csrf=$t" --data-urlencode "email=$1" --data-urlencode "motDePasse=$2" $B/login
  echo "|$(grep -i '^Retry-After:' $T/h | tr -d '\r' | awk '{print $2}')|$(tr -d '\n' < $T/r.html | grep -o 'alert-danger" role="alert">[^<]*' | sed 's/.*">//; s/^ *//')"
  cp $j $T/derniere
}

echo "== Dates au format français"
tentative amine.elfassi@etu.emsi.ma 'Etudiant@123' >/dev/null
P=$(curl -s -b $T/derniere $B/etudiant/accueil)
check "Absences de l'étudiant en jj/mm/aaaa" "MATCH" "$(echo "$P" | grep -qE 'text-nowrap">[0-9]{2}/[0-9]{2}/[0-9]{4}<' && echo MATCH)"
absent "  plus de date ISO" "MATCH" "$(echo "$P" | grep -qE 'text-nowrap">[0-9]{4}-[0-9]{2}-[0-9]{2}<' && echo MATCH)"

echo "== Par email : 3 échecs gratuits puis délai, et pas de verrouillage"
for i in 1 2 3; do check "Échec $i : message normal (200)" "200||Email ou mot de passe incorrect." "$(tentative admin@emsi.ma faux$i)"; done
check "Échec 4 : encore vérifié (200)" "200||" "$(tentative admin@emsi.ma faux4)"
R=$(tentative admin@emsi.ma 'Admin@123')
check "Tentative immédiate, MÊME avec le bon mot de passe : 429" "429|1|Trop de tentatives de connexion. Réessayez dans 1 seconde(s)." "$R"
sleep 1.2
check "Après 1 s : le vrai admin se connecte (302)" "302|" "$(tentative admin@emsi.ma 'Admin@123')"
check "Succès -> compteur email remis à zéro : échec suivant sans délai" "200||Email ou mot de passe incorrect." "$(tentative admin@emsi.ma faux5)"

echo "== Par IP : password spraying sur des emails différents"
# Chaque tentative prend ~1 s sur ce poste : on fait d'abord monter le délai de l'IP à >= 8 s
# (en respectant chaque Retry-After), pour que les vérifications suivantes tiennent dans la fenêtre.
D=0; n=0; PREMIER429=""
while [ $n -lt 30 ]; do
  R=$(tentative "spray$n@exemple.ma" 'Ete2026!'); n=$((n+1))
  if [ "${R%%|*}" = "429" ]; then
    D=$(echo "$R" | cut -d'|' -f2); PREMIER429=${PREMIER429:-$n}
    [ "$D" -ge 8 ] && break
    sleep "$D.3"
  fi
done
echo "     emails inventés essayés : $n ; premier 429 à la tentative $PREMIER429 ; délai atteint : $D s"
check "L'IP est freinée après ses échecs gratuits (Retry-After = $D s)" "OUI" "$([ -n "$PREMIER429" ] && [ "$D" -ge 8 ] && echo OUI)"
R1=$(tentative inconnu@exemple.ma 'Ete2026!')
R2=$(tentative k.alaoui@emsi.ma 'Ete2026!')
check "Email jamais essayé, même IP : 429" "429|" "$R1"
check "Email existant, même IP : 429" "429|" "$R2"
check "  même message (pas d'énumération des comptes)" "$(echo "${R1##*|}" | tr -d '0-9')" "$(echo "${R2##*|}" | tr -d '0-9')"
D=$(echo "$R2" | cut -d'|' -f2); sleep "$D.3"
R=$(tentative k.alaoui@emsi.ma 'Prof@123')
if [ "${R%%|*}" = "429" ]; then D=$(echo "$R" | cut -d'|' -f2); sleep "$D.3"; R=$(tentative k.alaoui@emsi.ma 'Prof@123'); fi
check "Plafond : délai jamais au-delà de 30 s" "OUI" "$([ "$D" -le 30 ] && echo OUI)"
check "Après Retry-After, un utilisateur légitime de cette IP se connecte (pas de verrouillage)" "302|" "$R"
echo "RESULTAT: $OK OK, $KO KO"
