package ma.emsi.ecole.service;

import ma.emsi.ecole.JpaTestBase;
import ma.emsi.ecole.dao.EnseignantDao;
import ma.emsi.ecole.entity.Classe;
import ma.emsi.ecole.entity.Enseignant;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
import ma.emsi.ecole.exception.SuppressionImpossibleException;
import ma.emsi.ecole.util.TransactionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Règles des services d'administration (phase 5) : unicité, suppressions refusées, affectations. */
class AdministrationServicesTest extends JpaTestBase {

    private final ClasseService classes = new ClasseService();
    private final MatiereService matieres = new MatiereService();
    private final EnseignantService enseignants = new EnseignantService();
    private final NoteService notes = new NoteService();
    private Donnees d;

    @BeforeEach
    void preparer() {
        d = creerDonnees();
    }

    private static List<String> codes(Set<Matiere> ms) {
        return ms.stream().map(Matiere::getCode).sorted().toList();
    }

    @Nested
    class Classes {

        @Test
        void creer_nomDejaPris_refuse() {
            assertThrows(DonneeInvalideException.class, () -> classes.creer("G1", null, null));
        }

        @Test
        void modifier_garderSonPropreNom_ok() {
            assertDoesNotThrow(() -> classes.modifier(d.classeG1, "G1", "5ème année", "IIR"));
            assertEquals("5ème année", classes.trouver(d.classeG1).getNiveau());
        }

        @Test
        @DisplayName("Suppression refusée si la classe contient des étudiants")
        void supprimer_avecEtudiants_refuse() {
            SuppressionImpossibleException ex = assertThrows(SuppressionImpossibleException.class,
                    () -> classes.supprimer(d.classeG1));
            assertTrue(ex.getMessage().contains("2 étudiant(s)"), ex.getMessage());
        }

        @Test
        @DisplayName("Classe vide (avec programme) : supprimée, ses lignes classe_matiere aussi")
        void supprimer_classeVide_ok() {
            Classe vide = classes.creer("G9", null, null);
            classes.definirMatieres(vide.getId(), Set.of(d.java, d.math));

            classes.supprimer(vide.getId());

            assertThrows(EntiteIntrouvableException.class, () -> classes.trouver(vide.getId()));
            assertEquals(2, matieres.lister().size());   // les matières elles-mêmes restent
        }

        @Test
        void definirMatieres_ajoutEtRetrait() {
            classes.definirMatieres(d.classeG2, Set.of(d.math));   // retire JAVA, garde MATH
            assertEquals(List.of("MATH"), codes(classes.trouver(d.classeG2).getMatieres()));
        }

        @Test
        @DisplayName("Retirer une matière déjà notée dans la classe : refusé, programme inchangé")
        void definirMatieres_retraitMatiereNotee_refuse() {
            notes.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, 12.0);

            SuppressionImpossibleException ex = assertThrows(SuppressionImpossibleException.class,
                    () -> classes.definirMatieres(d.classeG1, Set.of()));
            assertTrue(ex.getMessage().contains("JAVA"), ex.getMessage());
            assertEquals(List.of("JAVA"), codes(classes.trouver(d.classeG1).getMatieres()));
        }
    }

    @Nested
    class Matieres {

        @Test
        @DisplayName("Code mis en majuscules, coefficient décimal accepté")
        void creer_normalise() {
            Matiere m = matieres.creer(" res ", "Réseaux", 1.5);
            assertEquals("RES", m.getCode());
            assertEquals(1.5, m.getCoefficient());
        }

        @Test
        void creer_codeDejaPris_refuse() {
            assertThrows(DonneeInvalideException.class, () -> matieres.creer("java", "Doublon", 2.0));
        }

        @Test
        void creer_coefficientInvalide_refuse() {
            assertThrows(DonneeInvalideException.class, () -> matieres.creer("X1", "X", 0.0));
            assertThrows(DonneeInvalideException.class, () -> matieres.creer("X2", "X", 11.0));
            assertThrows(DonneeInvalideException.class, () -> matieres.creer("X3", "X", null));
        }

        @Test
        void creer_codeAvecCaracteresInterdits_refuse() {
            assertThrows(DonneeInvalideException.class, () -> matieres.creer("A B", "X", 1.0));
        }

        @Test
        @DisplayName("Matière référencée : suppression refusée avec le détail des références")
        void supprimer_referencee_refuse() {
            notes.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, 12.0);
            SuppressionImpossibleException ex = assertThrows(SuppressionImpossibleException.class,
                    () -> matieres.supprimer(d.java));
            assertEquals("Impossible de supprimer la matière JAVA : elle est référencée par "
                    + "2 classe(s), 1 enseignant(s), 1 note(s).", ex.getMessage());
        }

        @Test
        void supprimer_nonReferencee_ok() {
            Matiere libre = matieres.creer("LIBRE", "Matière libre", 1.0);
            matieres.supprimer(libre.getId());
            assertThrows(EntiteIntrouvableException.class, () -> matieres.trouver(libre.getId()));
        }
    }

    @Nested
    class Enseignants {

        @Test
        @DisplayName("Création : le nouvel enseignant peut se connecter avec son mot de passe initial")
        void creer_puisConnexion() {
            Enseignant cree = enseignants.creer("Haddad", "Rim", "Rim.Haddad@test.ma", "Initial123", "Web");
            UtilisateurConnecte u = new AuthService().authentifier("rim.haddad@test.ma", "Initial123");
            assertEquals(cree.getId(), u.getId());
            assertEquals(Enseignant.ROLE, u.getRole());
        }

        @Test
        void creer_emailDejaPris_refuse() {
            assertThrows(DonneeInvalideException.class,
                    () -> enseignants.creer("X", "Y", "ali@test.ma", "Initial123", null));
        }

        @Test
        void definirMatieres_remplaceLAffectation() {
            enseignants.definirMatieres(d.profJava, Set.of(d.math));
            assertEquals(List.of("MATH"), codes(enseignants.trouver(d.profJava).getMatieres()));
        }

        @Test
        @DisplayName("Enseignant ayant saisi des notes : suppression refusée")
        void supprimer_avecNotes_refuse() {
            notes.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.EXAMEN, 12.0);
            assertThrows(SuppressionImpossibleException.class, () -> enseignants.supprimer(d.profJava));
        }

        @Test
        @DisplayName("Enseignant sans note : supprimé avec ses affectations")
        void supprimer_sansNote_ok() {
            enseignants.supprimer(d.profMath);
            assertTrue(TransactionUtil.executer(em -> new EnseignantDao(em).findById(d.profMath)).isEmpty());
            assertTrue(matieres.lister().stream()
                    .filter(m -> m.getCode().equals("MATH"))
                    .allMatch(m -> m.getEnseignants().isEmpty()));
        }

        @Test
        void desactiver_puisReactiver() {
            enseignants.desactiver(d.profJava);
            assertFalse(enseignants.trouver(d.profJava).isActif());
            enseignants.reactiver(d.profJava);
            assertTrue(enseignants.trouver(d.profJava).isActif());
        }
    }

    @Test
    @DisplayName("Réinitialisation du mot de passe par l'administrateur")
    void reinitialiserMotDePasse() {
        new UtilisateurService().reinitialiserMotDePasse(d.etudiantA, "Nouveau456");
        assertDoesNotThrow(() -> new AuthService().authentifier("ali@test.ma", "Nouveau456"));
        assertThrows(DonneeInvalideException.class,
                () -> new UtilisateurService().reinitialiserMotDePasse(d.etudiantA, "faible"));
    }

    @Test
    @DisplayName("Tableau de bord : compteurs, effectifs et moyennes par classe")
    void tableauDeBord() {
        notes.saisirNote(d.profJava, d.etudiantA, d.java, TypeNote.CONTROLE, 14.0);   // G1 : A = 14
        notes.saisirNote(d.profJava, d.etudiantB, d.java, TypeNote.CONTROLE, 10.0);   // G1 : B = 10
        new EtudiantService().desactiver(d.etudiantB);                                 // ... puis désactivé

        TableauDeBord tb = new TableauDeBordService().calculer();

        assertEquals(3, tb.getNbEtudiants());
        assertEquals(2, tb.getNbEtudiantsActifs());
        assertEquals(2, tb.getNbEnseignants());
        assertEquals(2, tb.getNbClasses());
        assertEquals(2, tb.getNbMatieres());
        StatistiquesClasse g1 = tb.getClasses().get(0);
        StatistiquesClasse g2 = tb.getClasses().get(1);
        assertEquals("G1", g1.getNom());
        assertEquals(2, g1.getNbEtudiants());
        assertEquals(12.0, g1.getMoyenne(), 1e-9);   // désactivé compris dans la moyenne (historique)
        assertNull(g2.getMoyenne());                 // aucune note en G2
    }
}
