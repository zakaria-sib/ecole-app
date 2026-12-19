package ma.emsi.ecole.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import ma.emsi.ecole.entity.Absence;
import ma.emsi.ecole.entity.Admin;
import ma.emsi.ecole.entity.Classe;
import ma.emsi.ecole.entity.Enseignant;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.entity.Note;
import ma.emsi.ecole.entity.TypeNote;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Insère un jeu de données de démonstration au démarrage, UNIQUEMENT si la base ne contient aucun utilisateur.
 * Tout est fait dans une seule transaction : soit tout est inséré, soit rien (rollback).
 */
public class DataSeeder {

    private static final Logger LOG = Logger.getLogger(DataSeeder.class.getName());

    // Mots de passe de démonstration (documentés dans le README) ; seule leur empreinte BCrypt est stockée
    private static final String MDP_ADMIN = "Admin@123";
    private static final String MDP_ENSEIGNANT = "Prof@123";
    private static final String MDP_ETUDIANT = "Etudiant@123";

    // Graine fixe : les mêmes notes "aléatoires" à chaque réinitialisation de la base
    private final Random aleatoire = new Random(42);

    public void peuplerSiVide() {
        EntityManager em = JpaUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            long nbUtilisateurs = em.createQuery("SELECT COUNT(u) FROM Utilisateur u", Long.class)
                    .getSingleResult();
            if (nbUtilisateurs > 0) {
                LOG.info("Base déjà peuplée (" + nbUtilisateurs + " utilisateurs) : seeding ignoré");
                return;
            }
            LOG.info("Base vide : insertion des données de démonstration...");
            tx.begin();
            inserer(em);
            tx.commit();
            LOG.info("Données de démonstration insérées");
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    private void inserer(EntityManager em) {
        // ---------- Matières ----------
        List<Matiere> listeMatieres = List.of(
                new Matiere("JAVA", "Programmation avancée Java", 3),
                new Matiere("BDD", "Bases de données", 2),
                new Matiere("RES", "Réseaux informatiques", 2),
                new Matiere("SEC", "Sécurité des systèmes d'information", 3),
                new Matiere("MATH", "Mathématiques appliquées", 1.5));
        listeMatieres.forEach(em::persist);
        // Accès par code : Map<code, Matiere> construite avec un Stream
        Map<String, Matiere> m = listeMatieres.stream()
                .collect(Collectors.toMap(Matiere::getCode, Function.identity()));

        // ---------- Classes + matières enseignées dans chaque classe ----------
        Classe g1 = new Classe("4IIR-G1", "4ème année", "Ingénierie Informatique et Réseaux");
        Classe g2 = new Classe("4IIR-G2", "4ème année", "Ingénierie Informatique et Réseaux");
        Stream.of("JAVA", "BDD", "RES", "SEC").map(m::get).forEach(g1::ajouterMatiere);
        Stream.of("JAVA", "BDD", "MATH", "SEC").map(m::get).forEach(g2::ajouterMatiere);
        em.persist(g1);
        em.persist(g2);

        // ---------- Administrateur ----------
        em.persist(new Admin("Admin", "Système", "admin@emsi.ma", MotDePasseUtil.hacher(MDP_ADMIN)));

        // ---------- Enseignants + matières qu'ils enseignent ----------
        Enseignant alaoui = new Enseignant("Alaoui", "Karim", "k.alaoui@emsi.ma",
                MotDePasseUtil.hacher(MDP_ENSEIGNANT), "Génie logiciel");
        alaoui.ajouterMatiere(m.get("JAVA"));
        alaoui.ajouterMatiere(m.get("BDD"));

        Enseignant benali = new Enseignant("Benali", "Salma", "s.benali@emsi.ma",
                MotDePasseUtil.hacher(MDP_ENSEIGNANT), "Réseaux et sécurité");
        benali.ajouterMatiere(m.get("RES"));
        benali.ajouterMatiere(m.get("SEC"));

        Enseignant idrissi = new Enseignant("Idrissi", "Youssef", "y.idrissi@emsi.ma",
                MotDePasseUtil.hacher(MDP_ENSEIGNANT), "Mathématiques");
        idrissi.ajouterMatiere(m.get("MATH"));

        Stream.of(alaoui, benali, idrissi).forEach(em::persist);

        // Qui saisit les notes de quelle matière
        Map<String, Enseignant> enseignantDe = Map.of(
                "JAVA", alaoui, "BDD", alaoui, "RES", benali, "SEC", benali, "MATH", idrissi);

        // ---------- Étudiants ----------
        String[][] noms = {
                // classe G1
                {"El Fassi", "Amine"}, {"Bennani", "Sara"}, {"Tazi", "Youssef"}, {"Chraibi", "Imane"},
                {"Berrada", "Omar"}, {"Lahlou", "Khadija"}, {"Ouazzani", "Mehdi"}, {"El Amrani", "Nour"},
                // classe G2
                {"Kettani", "Hamza"}, {"Benjelloun", "Salma"}, {"Rami", "Ayoub"}, {"Sqalli", "Lina"},
                {"Mernissi", "Reda"}, {"Filali", "Hiba"}, {"Zniber", "Anas"}};

        List<Etudiant> etudiants = new ArrayList<>();
        for (int i = 0; i < noms.length; i++) {
            String nom = noms[i][0];
            String prenom = noms[i][1];
            String email = (prenom + "." + nom).toLowerCase().replace(" ", "") + "@etu.emsi.ma";
            Etudiant e = new Etudiant(nom, prenom, email, MotDePasseUtil.hacher(MDP_ETUDIANT),
                    String.format("E26%03d", i + 1),
                    LocalDate.of(2003 + i % 2, 1 + i % 12, 1 + (i * 7) % 28));
            (i < 8 ? g1 : g2).ajouterEtudiant(e);
            em.persist(e);
            etudiants.add(e);
        }

        // ---------- Notes : un contrôle par matière ; examen déjà passé sauf en SEC ----------
        int nbNotes = 0;
        for (Etudiant e : etudiants) {
            for (Matiere matiere : e.getClasse().getMatieres()) {
                Enseignant prof = enseignantDe.get(matiere.getCode());
                e.ajouterNote(new Note(noteAleatoire(), TypeNote.CONTROLE, matiere, prof));
                nbNotes++;
                if (!"SEC".equals(matiere.getCode())) {
                    e.ajouterNote(new Note(noteAleatoire(), TypeNote.EXAMEN, matiere, prof));
                    nbNotes++;
                }
            }
            e.getNotes().forEach(em::persist);
        }

        // ---------- Absences ----------
        ajouterAbsence(em, etudiants.get(0), m.get("JAVA"), LocalDate.of(2026, 11, 3), true, "Certificat médical");
        ajouterAbsence(em, etudiants.get(0), m.get("RES"), LocalDate.of(2026, 11, 17), false, null);
        ajouterAbsence(em, etudiants.get(2), m.get("BDD"), LocalDate.of(2026, 11, 10), false, null);
        ajouterAbsence(em, etudiants.get(5), m.get("SEC"), LocalDate.of(2026, 12, 1), true, "Compétition sportive universitaire");
        ajouterAbsence(em, etudiants.get(9), m.get("MATH"), LocalDate.of(2026, 11, 24), false, null);
        ajouterAbsence(em, etudiants.get(12), m.get("JAVA"), LocalDate.of(2026, 12, 8), true, "Raison familiale");

        LOG.info(String.format("Seeding : %d matières, 2 classes, 1 admin, 3 enseignants, %d étudiants, %d notes, 6 absences",
                listeMatieres.size(), etudiants.size(), nbNotes));
    }

    private void ajouterAbsence(EntityManager em, Etudiant e, Matiere matiere, LocalDate date,
                                boolean justifiee, String motif) {
        Absence a = new Absence(date, justifiee, motif, matiere);
        e.ajouterAbsence(a);
        em.persist(a);
    }

    /** Note entre 6 et 19, arrondie au quart de point. */
    private double noteAleatoire() {
        return Math.round((6 + aleatoire.nextDouble() * 13) * 4) / 4.0;
    }
}
