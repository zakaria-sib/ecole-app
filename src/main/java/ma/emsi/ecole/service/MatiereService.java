package ma.emsi.ecole.service;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.dao.AbsenceDao;
import ma.emsi.ecole.dao.MatiereDao;
import ma.emsi.ecole.dao.NoteDao;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.exception.SuppressionImpossibleException;
import ma.emsi.ecole.util.TransactionUtil;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MatiereService {

    /** Liste d'administration : matières avec leurs enseignants. */
    public List<Matiere> lister() {
        return TransactionUtil.executer(em -> new MatiereDao(em).findAllAvecEnseignants());
    }

    /** Pour les cases à cocher d'affectation (sans associations). */
    public List<Matiere> listerSimple() {
        return TransactionUtil.executer(em -> new MatiereDao(em).findAllTriees());
    }

    public Matiere trouver(Long id) {
        return TransactionUtil.executer(em -> new MatiereDao(em).getById(id));
    }

    public Matiere creer(String code, String nom, Double coefficient) {
        String codeOk = Validation.code(code);
        String nomOk = Validation.obligatoire(nom, "nom", 100);
        double coefOk = Validation.coefficient(coefficient);
        return TransactionUtil.executer(em -> {
            verifierCodeLibre(em, codeOk, null);
            return new MatiereDao(em).save(new Matiere(codeOk, nomOk, coefOk));
        });
    }

    public Matiere modifier(Long id, String code, String nom, Double coefficient) {
        String codeOk = Validation.code(code);
        String nomOk = Validation.obligatoire(nom, "nom", 100);
        double coefOk = Validation.coefficient(coefficient);
        return TransactionUtil.executer(em -> {
            Matiere matiere = new MatiereDao(em).getById(id);
            verifierCodeLibre(em, codeOk, id);
            matiere.setCode(codeOk);
            matiere.setNom(nomOk);
            matiere.setCoefficient(coefOk);
            return matiere;
        });
    }

    /**
     * Suppression refusée si la matière est référencée : notes, absences, programmes de classe, enseignants.
     * Le message indique ce qui la retient, pour que l'administrateur sache quoi détacher.
     */
    public void supprimer(Long id) {
        TransactionUtil.executerSansResultat(em -> {
            MatiereDao matiereDao = new MatiereDao(em);
            Matiere matiere = matiereDao.getById(id);

            Map<String, Long> references = new LinkedHashMap<>();
            references.put("classe(s)", matiereDao.countClasses(id));
            references.put("enseignant(s)", matiereDao.countEnseignants(id));
            references.put("note(s)", new NoteDao(em).countByMatiere(id));
            references.put("absence(s)", new AbsenceDao(em).countByMatiere(id));

            String detail = references.entrySet().stream()
                    .filter(r -> r.getValue() > 0)
                    .map(r -> r.getValue() + " " + r.getKey())
                    .collect(Collectors.joining(", "));
            if (!detail.isEmpty()) {
                throw new SuppressionImpossibleException("Impossible de supprimer la matière "
                        + matiere.getCode() + " : elle est référencée par " + detail + ".");
            }
            matiereDao.delete(matiere);
        });
    }

    private void verifierCodeLibre(EntityManager em, String code, Long idExclu) {
        new MatiereDao(em).findByCode(code)
                .filter(existante -> !existante.getId().equals(idExclu))
                .ifPresent(existante -> {
                    throw new DonneeInvalideException("Le code « " + code + " » est déjà utilisé.");
                });
    }
}
