package ma.emsi.ecole.service;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.dao.AbsenceDao;
import ma.emsi.ecole.dao.ClasseDao;
import ma.emsi.ecole.dao.EtudiantDao;
import ma.emsi.ecole.dao.MatiereDao;
import ma.emsi.ecole.dao.NoteDao;
import ma.emsi.ecole.entity.Classe;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.exception.EntiteIntrouvableException;
import ma.emsi.ecole.exception.SuppressionImpossibleException;
import ma.emsi.ecole.util.TransactionUtil;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class ClasseService {

    /** Toutes les classes, triées par nom, avec leurs matières chargées (affichage des codes). */
    public List<Classe> lister() {
        return TransactionUtil.executer(em -> new ClasseDao(em).findAllAvecMatieres());
    }

    /** Pour les listes déroulantes (sans les matières). */
    public List<Classe> listerSimple() {
        return TransactionUtil.executer(em -> new ClasseDao(em).findAllTriees());
    }

    public Map<Long, Long> nombreEtudiantsParClasse() {
        return TransactionUtil.executer(em -> new ClasseDao(em).nombreEtudiantsParClasse());
    }

    public Classe trouver(Long id) {
        return TransactionUtil.executer(em -> new ClasseDao(em).findByIdAvecMatieres(id)
                .orElseThrow(() -> new EntiteIntrouvableException("Classe", "id = " + id)));
    }

    public Classe creer(String nom, String niveau, String filiere) {
        String nomOk = Validation.obligatoire(nom, "nom", 30);
        String niveauOk = Validation.facultatif(niveau, "niveau", 30);
        String filiereOk = Validation.facultatif(filiere, "filière", 60);
        return TransactionUtil.executer(em -> {
            verifierNomLibre(em, nomOk, null);
            return new ClasseDao(em).save(new Classe(nomOk, niveauOk, filiereOk));
        });
    }

    public Classe modifier(Long id, String nom, String niveau, String filiere) {
        String nomOk = Validation.obligatoire(nom, "nom", 30);
        String niveauOk = Validation.facultatif(niveau, "niveau", 30);
        String filiereOk = Validation.facultatif(filiere, "filière", 60);
        return TransactionUtil.executer(em -> {
            Classe classe = new ClasseDao(em).getById(id);
            verifierNomLibre(em, nomOk, id);
            classe.setNom(nomOk);
            classe.setNiveau(niveauOk);
            classe.setFiliere(filiereOk);
            return classe;
        });
    }

    /**
     * Suppression refusée tant que des étudiants sont rattachés à la classe.
     * Les lignes de classe_matiere (association possédée par la classe) sont supprimées avec elle.
     */
    public void supprimer(Long id) {
        TransactionUtil.executerSansResultat(em -> {
            ClasseDao classeDao = new ClasseDao(em);
            Classe classe = classeDao.getById(id);
            long nbEtudiants = new EtudiantDao(em).countByClasse(id);
            if (nbEtudiants > 0) {
                throw new SuppressionImpossibleException(String.format(
                        "Impossible de supprimer la classe %s : elle contient %d étudiant(s). "
                                + "Affectez-les d'abord à une autre classe.", classe.getNom(), nbEtudiants));
            }
            classeDao.delete(classe);
        });
    }

    /**
     * Définit le programme de la classe (cases cochées du formulaire).
     * Retirer une matière est refusé si des notes ou absences existent déjà pour elle dans cette classe.
     */
    public void definirMatieres(Long classeId, Set<Long> matiereIds) {
        TransactionUtil.executerSansResultat(em -> {
            Classe classe = new ClasseDao(em).getById(classeId);
            MatiereDao matiereDao = new MatiereDao(em);
            Set<Matiere> voulues = matiereIds.stream()
                    .map(matiereDao::getById)                 // EntiteIntrouvableException si id falsifié
                    .collect(Collectors.toSet());

            // Matières à retirer = actuelles - voulues (copie : on ne modifie pas un Set pendant son parcours)
            Set<Matiere> aRetirer = classe.getMatieres().stream()
                    .filter(m -> !voulues.contains(m))
                    .collect(Collectors.toSet());
            for (Matiere matiere : aRetirer) {
                verifierRetraitPossible(em, classe, matiere);
                classe.retirerMatiere(matiere);
            }
            voulues.forEach(classe::ajouterMatiere);         // Set : les matières déjà présentes sont ignorées
        });
    }

    private void verifierRetraitPossible(EntityManager em, Classe classe, Matiere matiere) {
        long nbNotes = new NoteDao(em).countByClasseEtMatiere(classe.getId(), matiere.getId());
        long nbAbsences = new AbsenceDao(em).countByClasseEtMatiere(classe.getId(), matiere.getId());
        if (nbNotes + nbAbsences > 0) {
            throw new SuppressionImpossibleException(String.format(
                    "Impossible de retirer %s du programme de %s : %d note(s) et %d absence(s) y sont déjà enregistrées.",
                    matiere.getCode(), classe.getNom(), nbNotes, nbAbsences));
        }
    }

    private void verifierNomLibre(EntityManager em, String nom, Long idExclu) {
        new ClasseDao(em).findByNom(nom)
                .filter(existante -> !existante.getId().equals(idExclu))
                .ifPresent(existante -> {
                    throw new DonneeInvalideException("Une classe nommée « " + nom + " » existe déjà.");
                });
    }
}
