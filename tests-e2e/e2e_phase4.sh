#!/usr/bin/env bash
# Vérifications de bout en bout de la phase 4 (curl + cookie jar).
B=${B:-http://localhost:8080}
T=$(mktemp -d)
OK=0; KO=0
check() { # check "libellé" "attendu" "obtenu"
  if [[ "$3" == *"$2"* ]]; then echo "  OK  $1"; OK=$((OK+1)); else echo "  KO  $1  (attendu: $2 | obtenu: $3)"; KO=$((KO+1)); fi
}
code() { curl -s -o /dev/null -w "%{http_code} %{redirect_url}" "$@"; }
jeton() { grep -o 'name="_csrf" value="[^"]*"' "$1" | head -1 | sed 's/.*value="//; s/"$//'; }
login() { # login jar email mdp -> code + redirect
  curl -s -c "$1" -b "$1" "$B/login" -o "$T/l.html"
  local tok; tok=$(jeton "$T/l.html")
  curl -s -c "$1" -b "$1" -o "$T/lp.html" -w "%{http_code} %{redirect_url}" \
       --data-urlencode "_csrf=$tok" --data-urlencode "email=$2" --data-urlencode "motDePasse=$3" "$B/login"
}

echo "== Accès anonyme"
check "GET / anonyme -> /login" "302 $B/login" "$(code $B/)"
check "GET /admin/tableau-de-bord anonyme -> /login" "302 $B/login" "$(code $B/admin/tableau-de-bord)"
check "GET /assets/css/app.css public" "200" "$(code $B/assets/css/app.css)"

echo "== En-têtes et cookie"
H=$(curl -s -D - -o /dev/null "$B/login")
check "CSP" "Content-Security-Policy: default-src 'self'" "$H"
check "nosniff" "X-Content-Type-Options: nosniff" "$H"
check "X-Frame-Options" "X-Frame-Options: DENY" "$H"
check "Cache-Control no-store" "Cache-Control: no-store" "$H"
COOKIE=$(echo "$H" | grep -i '^Set-Cookie: JSESSIONID')
check "Cookie HttpOnly" "HttpOnly" "$COOKIE"
check "Cookie SameSite=Lax" "SameSite=Lax" "$COOKIE"

echo "== Connexion"
check "Mauvais mot de passe -> 200 + message" "200" "$(login $T/x admin@emsi.ma faux)"
check "  message générique" "Email ou mot de passe incorrect" "$(cat $T/lp.html)"
login $T/xss '<script>alert(1)</script>' x >/dev/null
check "Email réaffiché échappé (XSS)" '&lt;script&gt;alert(1)&lt;/script&gt;' "$(cat $T/lp.html)"
check "Pas de <script> brut injecté" "0" "$(grep -c '<script>alert' $T/lp.html)"

curl -s -c $T/fix -b $T/fix "$B/login" -o /dev/null
AVANT=$(grep JSESSIONID $T/fix | awk '{print $7}')
check "Admin -> tableau de bord" "302 $B/admin/tableau-de-bord" "$(login $T/fix admin@emsi.ma 'Admin@123')"
APRES=$(grep JSESSIONID $T/fix | awk '{print $7}')
check "ID de session changé après connexion (fixation)" "change" "$([[ -n "$AVANT" && "$AVANT" != "$APRES" ]] && echo change || echo identique)"
curl -s -b $T/fix "$B/admin/tableau-de-bord" -o $T/a.html
check "Page admin affiche le nom" "Système Admin" "$(cat $T/a.html)"
check "GET /login déjà connecté -> accueil" "302 $B/admin/tableau-de-bord" "$(code -b $T/fix $B/login)"
check "Admin sur /admin/inconnue -> 404" "404" "$(code -b $T/fix $B/admin/inconnue)"
curl -s -b $T/fix "$B/admin/inconnue" -o $T/404.html
check "  page 404 générique" "Page introuvable" "$(cat $T/404.html)"
check "Admin sur /etudiant/accueil -> 403" "403" "$(code -b $T/fix $B/etudiant/accueil)"

echo "== Rôles"
check "Étudiant -> son accueil" "302 $B/etudiant/accueil" "$(login $T/etu sara.bennani@etu.emsi.ma 'Etudiant@123')"
check "Étudiant sur /etudiant/accueil -> 200" "200" "$(code -b $T/etu $B/etudiant/accueil)"
check "Étudiant sur /admin/tableau-de-bord -> 403" "403" "$(code -b $T/etu $B/admin/tableau-de-bord)"
curl -s -b $T/etu "$B/admin/tableau-de-bord" -o $T/403.html
check "  page 403 générique" "Accès refusé" "$(cat $T/403.html)"
check "  pas de trace technique" "0" "$(grep -ciE 'exception|stack|jetty|at ma\.emsi' $T/403.html)"
check "Étudiant sur /enseignant/accueil -> 403" "403" "$(code -b $T/etu $B/enseignant/accueil)"
check "Étudiant sur /administration (pas une zone) -> 404" "404" "$(code -b $T/etu $B/administration)"
check "Enseignant -> son accueil" "302 $B/enseignant/accueil" "$(login $T/ens k.alaoui@emsi.ma 'Prof@123')"
check "Enseignant sur /etudiant/accueil -> 403" "403" "$(code -b $T/ens $B/etudiant/accueil)"

echo "== CSRF et déconnexion"
check "GET /logout -> 405" "405" "$(code -b $T/ens $B/logout)"
check "POST /logout sans jeton -> 403" "403" "$(code -b $T/ens -X POST $B/logout)"
check "POST /logout jeton faux -> 403" "403" "$(code -b $T/ens --data '_csrf=faux' $B/logout)"
curl -s -b $T/ens "$B/enseignant/accueil" -o $T/e.html
TOK=$(jeton $T/e.html)
check "POST /logout jeton valide -> login" "302 $B/login?motif=deconnecte" "$(code -b $T/ens -c $T/ens --data-urlencode "_csrf=$TOK" $B/logout)"
check "Après déconnexion, page protégée -> login" "302 $B/login" "$(code -b $T/ens $B/enseignant/accueil)"
check "POST /login sans jeton (session existante) -> 403" "403" "$(code -b $T/x --data 'email=a&motDePasse=b' $B/login)"
check "POST sans aucune session -> login?motif=expiree" "302 $B/login?motif=expiree" "$(code --data 'email=a&motDePasse=b' $B/login)"
check "Motif inconnu non reflété" "0" "$(curl -s "$B/login?motif=%3Cb%3Epirate" | grep -c 'pirate')"

echo "RESULTAT: $OK OK, $KO KO"
echo "$T"
