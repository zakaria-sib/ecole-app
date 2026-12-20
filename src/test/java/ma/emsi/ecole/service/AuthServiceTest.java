package ma.emsi.ecole.service;

import ma.emsi.ecole.JpaTestBase;
import ma.emsi.ecole.dao.UtilisateurDao;
import ma.emsi.ecole.entity.Admin;
import ma.emsi.ecole.entity.Enseignant;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.exception.AccesRefuseException;
import ma.emsi.ecole.exception.AuthentificationException;
import ma.emsi.ecole.util.TransactionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthServiceTest extends JpaTestBase {

    private final AuthService auth = new AuthService();
    private final UtilisateurService utilisateurs = new UtilisateurService();
    private Donnees d;

    @BeforeEach
    void preparer() {
        d = creerDonnees();
    }

    @Test
    @DisplayName("Connexion réussie : objet de session immuable avec le rôle polymorphe")
    void authentifier_ok() {
        UtilisateurConnecte u = auth.authentifier("  ALI@test.ma ", MDP_TEST);   // email insensible à la casse
        assertEquals(d.etudiantA, u.getId());
        assertEquals(Etudiant.ROLE, u.getRole());
        assertEquals("Ali Alami", u.getNomComplet());

        assertEquals(Enseignant.ROLE, auth.authentifier("prof.java@test.ma", MDP_TEST).getRole());
    }

    @Test
    @DisplayName("Mauvais mot de passe et email inconnu : même message générique")
    void authentifier_echec_messageGenerique() {
        AuthentificationException mauvaisMdp = assertThrows(AuthentificationException.class,
                () -> auth.authentifier("ali@test.ma", "mauvais"));
        AuthentificationException inconnu = assertThrows(AuthentificationException.class,
                () -> auth.authentifier("personne@test.ma", MDP_TEST));

        assertEquals(AuthService.MSG_IDENTIFIANTS, mauvaisMdp.getMessage());
        assertEquals(mauvaisMdp.getMessage(), inconnu.getMessage());
        assertThrows(AuthentificationException.class, () -> auth.authentifier(null, null));
    }

    @Test
    @DisplayName("Compte désactivé : connexion refusée ; réactivé : connexion possible")
    void authentifier_compteDesactive_refuse() {
        new EtudiantService().desactiver(d.etudiantA);

        AuthentificationException ex = assertThrows(AuthentificationException.class,
                () -> auth.authentifier("ali@test.ma", MDP_TEST));
        assertEquals(AuthService.MSG_DESACTIVE, ex.getMessage());

        new EtudiantService().reactiver(d.etudiantA);
        assertDoesNotThrow(() -> auth.authentifier("ali@test.ma", MDP_TEST));
    }

    @Test
    @DisplayName("estToujoursActif : vrai, puis faux après désactivation, faux pour un id inexistant")
    void estToujoursActif() {
        assertTrue(auth.estToujoursActif(d.etudiantA));
        new EtudiantService().desactiver(d.etudiantA);
        assertFalse(auth.estToujoursActif(d.etudiantA));
        assertFalse(auth.estToujoursActif(987654L));
    }

    @Test
    @DisplayName("Un enseignant désactivé ne peut plus se connecter")
    void authentifier_enseignantDesactive_refuse() {
        utilisateurs.desactiver(d.profJava);
        assertThrows(AuthentificationException.class, () -> auth.authentifier("prof.java@test.ma", MDP_TEST));
    }

    @Test
    @DisplayName("Le dernier administrateur actif ne peut pas être désactivé")
    void desactiver_dernierAdmin_refuse() {
        Long admin1 = TransactionUtil.executer(em ->
                new UtilisateurDao(em).save(new Admin("Un", "Admin", "admin1@test.ma", EMPREINTE_TEST)).getId());
        assertThrows(AccesRefuseException.class, () -> utilisateurs.desactiver(admin1));

        Long admin2 = TransactionUtil.executer(em ->
                new UtilisateurDao(em).save(new Admin("Deux", "Admin", "admin2@test.ma", EMPREINTE_TEST)).getId());
        utilisateurs.desactiver(admin1);                                         // il en reste un : OK
        assertThrows(AccesRefuseException.class, () -> utilisateurs.desactiver(admin2));
        assertTrue(auth.authentifier("admin2@test.ma", MDP_TEST).aLeRole(Admin.ROLE));
    }
}
