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
}
