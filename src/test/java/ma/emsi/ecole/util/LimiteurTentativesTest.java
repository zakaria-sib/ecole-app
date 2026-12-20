package ma.emsi.ecole.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LimiteurTentativesTest {

    /** Horloge que le test fait avancer à la main : aucun Thread.sleep, tests instantanés et déterministes. */
    private static final class HorlogeReglable extends Clock {
        private Instant maintenant = Instant.parse("2026-01-01T08:00:00Z");

        void avancer(Duration duree) {
            maintenant = maintenant.plus(duree);
        }

        @Override
        public Instant instant() {
            return maintenant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    private static final String ADMIN = "admin@emsi.ma";
    private static final String IP_A = "10.0.0.1";
    private static final String IP_B = "10.0.0.2";

    private HorlogeReglable horloge;
    private LimiteurTentatives limiteur;

    @BeforeEach
    void preparer() {
        horloge = new HorlogeReglable();
        limiteur = new LimiteurTentatives(horloge);
    }

    private void echecs(int n, String email, String ip) {
        IntStream.range(0, n).forEach(i -> limiteur.echec(email, ip));
    }

    @Test
    @DisplayName("Délai progressif 1, 2, 4, 8, 16 puis plafonné à 30 s")
    void delaiProgressifPlafonne() {
        assertEquals(1, LimiteurTentatives.delai(1).getSeconds());
        assertEquals(2, LimiteurTentatives.delai(2).getSeconds());
        assertEquals(4, LimiteurTentatives.delai(3).getSeconds());
        assertEquals(16, LimiteurTentatives.delai(5).getSeconds());
        assertEquals(30, LimiteurTentatives.delai(6).getSeconds());
        assertEquals(30, LimiteurTentatives.delai(1000).getSeconds());
    }

    @Test
    @DisplayName("Par email : 3 échecs gratuits, puis attente croissante")
    void parEmail() {
        echecs(3, ADMIN, IP_A);
        assertEquals(0, limiteur.secondesAvantTentative(ADMIN, IP_A));
        limiteur.echec(ADMIN, IP_A);                                      // 4e échec
        assertEquals(1, limiteur.secondesAvantTentative(ADMIN, IP_A));
        limiteur.echec(ADMIN, IP_A);                                      // 5e
        assertEquals(2, limiteur.secondesAvantTentative(ADMIN, IP_A));
        horloge.avancer(Duration.ofSeconds(2));
        assertEquals(0, limiteur.secondesAvantTentative(ADMIN, IP_A));    // délai écoulé : autorisé
    }

    @Test
    @DisplayName("Attaque répartie sur plusieurs IP : le compteur par email freine quand même")
    void plusieursIp_memeEmail() {
        limiteur.echec(ADMIN, IP_A);
        limiteur.echec(ADMIN, IP_B);
        limiteur.echec(ADMIN, "10.0.0.3");
        limiteur.echec(ADMIN, "10.0.0.4");
        assertEquals(1, limiteur.secondesAvantTentative(ADMIN, "10.0.0.5"));   // nouvelle IP : freinée aussi
    }

    @Test
    @DisplayName("Password spraying : une IP qui échoue sur 11 emails différents est freinée")
    void parIp() {
        IntStream.range(0, 10).forEach(i -> limiteur.echec("victime" + i + "@emsi.ma", IP_A));
        assertEquals(0, limiteur.secondesAvantTentative("autre@emsi.ma", IP_A));
        limiteur.echec("victime10@emsi.ma", IP_A);                        // 11e échec de cette IP
        assertEquals(1, limiteur.secondesAvantTentative("autre@emsi.ma", IP_A));
        assertEquals(0, limiteur.secondesAvantTentative("autre@emsi.ma", IP_B));   // les autres IP : libres
    }

    @Test
    @DisplayName("Pas de verrouillage : même après 1000 échecs, l'attente ne dépasse jamais 30 s")
    void jamaisDeVerrouillage() {
        echecs(1000, ADMIN, IP_A);
        assertEquals(30, limiteur.secondesAvantTentative(ADMIN, IP_B));
        horloge.avancer(Duration.ofSeconds(30));
        assertEquals(0, limiteur.secondesAvantTentative(ADMIN, IP_B));    // le vrai admin peut se connecter
    }

    @Test
    @DisplayName("Succès : remet à zéro l'email, PAS l'IP")
    void succes() {
        IntStream.range(0, 11).forEach(i -> limiteur.echec("victime" + i + "@emsi.ma", IP_A));
        echecs(5, "moi@emsi.ma", IP_B);
        limiteur.succes("moi@emsi.ma");
        assertEquals(0, limiteur.secondesAvantTentative("moi@emsi.ma", IP_B));
        limiteur.succes("victime0@emsi.ma");                              // l'attaquant se connecte à SON compte…
        assertEquals(1, limiteur.secondesAvantTentative("x@emsi.ma", IP_A));   // … son IP reste freinée
    }

    @Test
    @DisplayName("Email normalisé : majuscules et espaces ne contournent pas le compteur")
    void emailNormalise() {
        limiteur.echec("Admin@EMSI.ma", IP_A);
        limiteur.echec(" admin@emsi.ma ", IP_A);
        limiteur.echec("ADMIN@emsi.ma", IP_A);
        limiteur.echec(ADMIN, IP_A);
        assertEquals(1, limiteur.secondesAvantTentative(ADMIN, IP_B));
    }

    @Test
    @DisplayName("Compteur oublié après 15 min sans échec")
    void oubli() {
        echecs(6, ADMIN, IP_A);
        horloge.avancer(LimiteurTentatives.OUBLI);
        limiteur.echec(ADMIN, IP_A);                                      // repart de 1
        assertEquals(0, limiteur.secondesAvantTentative(ADMIN, IP_A));
    }

    @Test
    @DisplayName("Mémoire : les entrées de plus de 15 min sont supprimées (au plus tard 1 min après)")
    void expiration() {
        IntStream.range(0, 500).forEach(i -> limiteur.echec("faux" + i + "@x.ma", "10.1.0." + i));
        assertEquals(1000, limiteur.taille());                            // 500 emails + 500 IP
        horloge.avancer(LimiteurTentatives.OUBLI.plusMinutes(1));
        limiteur.echec(ADMIN, IP_A);
        assertEquals(2, limiteur.taille());                               // seules les 2 nouvelles restent
    }

    @Test
    @DisplayName("Mémoire : plafond strict, même si toutes les entrées sont récentes (attaque distribuée)")
    void plafond() {
        LimiteurTentatives petit = new LimiteurTentatives(horloge, 100);
        IntStream.range(0, 100_000).forEach(i -> {
            petit.echec("aleatoire" + i + "@x.ma", "2001:db8::" + Integer.toHexString(i));
            if (i % 1000 == 0) {
                horloge.avancer(Duration.ofMillis(1));
            }
        });
        assertEquals(100, petit.taille());
    }

    @Test
    @DisplayName("Plafond : les plus anciennes partent d'abord, le compte attaqué reste freiné")
    void plafond_garde_le_compte_attaque() {
        LimiteurTentatives petit = new LimiteurTentatives(horloge, 100);
        IntStream.range(0, 60).forEach(i -> petit.echec("ancien" + i + "@x.ma", "10.2.0." + i));   // 120 entrées
        horloge.avancer(Duration.ofSeconds(10));
        IntStream.range(0, 5).forEach(i -> petit.echec(ADMIN, IP_A));    // attaque en cours sur l'admin
        horloge.avancer(Duration.ofSeconds(1));
        IntStream.range(0, 30).forEach(i -> petit.echec("nouveau" + i + "@x.ma", "10.3.0." + i));
        assertEquals(100, petit.taille());
        assertTrue(petit.secondesAvantTentative(ADMIN, IP_B) > 0);       // toujours freiné
    }

    @Test
    @DisplayName("Email géant : tronqué à 254 caractères (clé de taille bornée, même compteur)")
    void emailGeant() {
        String base = "a".repeat(254);
        limiteur.echec(base + "x".repeat(100_000), IP_A);
        limiteur.echec(base + "y".repeat(50_000), IP_B);
        limiteur.echec(base, "10.0.0.3");
        limiteur.echec(base + "z", "10.0.0.4");
        assertEquals(1, limiteur.secondesAvantTentative(base, "10.0.0.5"));   // 4 échecs sur la même clé
    }
}
