package ma.emsi.ecole;

import ma.emsi.ecole.dao.ClasseDao;
import ma.emsi.ecole.dao.EnseignantDao;
import ma.emsi.ecole.dao.EtudiantDao;
import ma.emsi.ecole.dao.MatiereDao;
import ma.emsi.ecole.entity.Classe;
import ma.emsi.ecole.entity.Enseignant;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.util.JpaUtil;
import ma.emsi.ecole.util.MotDePasseUtil;
import ma.emsi.ecole.util.TransactionUtil;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Base des tests d'intégration : unité testPU (H2 en mémoire), base vidée avant chaque test
 * pour que les tests soient indépendants les uns des autres.
 */
public abstract class JpaTestBase {

    /** Calculée une seule fois : BCrypt est volontairement lent. */
    protected static final String MDP_TEST = "Secret123";
    protected static final String EMPREINTE_TEST = MotDePasseUtil.hacher(MDP_TEST);

    // Ordre imposé par les clés étrangères : les tables "filles" d'abord
    private static final List<String> TABLES = List.of(
            "note", "absence", "enseignant_matiere", "classe_matiere",
            "etudiant", "enseignant", "admin", "utilisateur", "classe", "matiere");

    @BeforeAll
    static void demarrerJpa() {
        JpaUtil.init(JpaUtil.UNITE_TEST, Map.of());
    }

    @AfterAll
    static void arreterJpa() {
        JpaUtil.close();
    }

    @BeforeEach
    void viderBase() {
        TransactionUtil.executerSansResultat(em ->
                TABLES.forEach(table -> em.createNativeQuery("DELETE FROM " + table).executeUpdate()));
    }

    /** Identifiants du jeu de données commun aux tests. */
    protected static class Donnees {
        public Long classeG1;      // matières : JAVA
        public Long classeG2;      // matières : JAVA, MATH
        public Long java;          // coefficient 3
        public Long math;          // coefficient 1.5
        public Long profJava;      // enseigne JAVA
        public Long profMath;      // enseigne MATH
        public Long etudiantA;     // G1
        public Long etudiantB;     // G1
        public Long etudiantC;     // G2
    }

    protected Donnees creerDonnees() {
        return TransactionUtil.executer(em -> {
            MatiereDao matiereDao = new MatiereDao(em);
            Matiere java = matiereDao.save(new Matiere("JAVA", "Java avancé", 3));
            Matiere math = matiereDao.save(new Matiere("MATH", "Mathématiques", 1.5));

            Classe g1 = new Classe("G1", "4ème année", "IIR");
            g1.ajouterMatiere(java);
            Classe g2 = new Classe("G2", "4ème année", "IIR");
            g2.ajouterMatiere(java);
            g2.ajouterMatiere(math);
            ClasseDao classeDao = new ClasseDao(em);
            classeDao.save(g1);
            classeDao.save(g2);

            Enseignant profJava = new Enseignant("Prof", "Java", "prof.java@test.ma", EMPREINTE_TEST, "Info");
            profJava.ajouterMatiere(java);
            Enseignant profMath = new Enseignant("Prof", "Math", "prof.math@test.ma", EMPREINTE_TEST, "Maths");
            profMath.ajouterMatiere(math);
            EnseignantDao enseignantDao = new EnseignantDao(em);
            enseignantDao.save(profJava);
            enseignantDao.save(profMath);

            Etudiant a = etudiant("Alami", "Ali", "E1", g1);
            Etudiant b = etudiant("Bennis", "Badr", "E2", g1);
            Etudiant c = etudiant("Cherkaoui", "Chama", "E3", g2);
            EtudiantDao etudiantDao = new EtudiantDao(em);
            List.of(a, b, c).forEach(etudiantDao::save);

            Donnees d = new Donnees();
            d.classeG1 = g1.getId();
            d.classeG2 = g2.getId();
            d.java = java.getId();
            d.math = math.getId();
            d.profJava = profJava.getId();
            d.profMath = profMath.getId();
            d.etudiantA = a.getId();
            d.etudiantB = b.getId();
            d.etudiantC = c.getId();
            return d;
        });
    }

    private static Etudiant etudiant(String nom, String prenom, String matricule, Classe classe) {
        Etudiant e = new Etudiant(nom, prenom, prenom.toLowerCase() + "@test.ma", EMPREINTE_TEST,
                matricule, LocalDate.of(2003, 5, 10));
        classe.ajouterEtudiant(e);
        return e;
    }
}
