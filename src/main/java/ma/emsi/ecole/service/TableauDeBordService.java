package ma.emsi.ecole.service;

import ma.emsi.ecole.dao.ClasseDao;
import ma.emsi.ecole.dao.EnseignantDao;
import ma.emsi.ecole.dao.EtudiantDao;
import ma.emsi.ecole.dao.MatiereDao;
import ma.emsi.ecole.entity.Classe;
import ma.emsi.ecole.util.TransactionUtil;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

public class TableauDeBordService {

    private final MoyenneService moyenneService = new MoyenneService();

    public TableauDeBord calculer() {
        // 1) Compteurs et effectifs : une seule transaction de lecture
        Comptages c = TransactionUtil.executer(em -> new Comptages(
                new EtudiantDao(em).count(),
                new EtudiantDao(em).countActifs(),
                new EnseignantDao(em).count(),
                new MatiereDao(em).count(),
                new ClasseDao(em).findAllTriees(),
                new ClasseDao(em).nombreEtudiantsParClasse()));

        // 2) Moyenne de chaque classe (étudiants désactivés compris : l'historique compte)
        List<StatistiquesClasse> lignes = c.classes.stream()
                .map(classe -> new StatistiquesClasse(
                        classe.getId(),
                        classe.getNom(),
                        c.effectifs.getOrDefault(classe.getId(), 0L),
                        moyenneOuNull(classe.getId())))
                .toList();

        return new TableauDeBord(c.nbEtudiants, c.nbEtudiantsActifs, c.nbEnseignants,
                c.classes.size(), c.nbMatieres, lignes);
    }

    /** OptionalDouble -> Double (null = aucune note) : la JSP affiche alors « — ». */
    private Double moyenneOuNull(Long classeId) {
        OptionalDouble moyenne = moyenneService.moyenneClasse(classeId);
        return moyenne.isPresent() ? moyenne.getAsDouble() : null;
    }

    /** Résultat intermédiaire de la lecture en base (record Java 16+ : classe de données immuable). */
    private record Comptages(long nbEtudiants, long nbEtudiantsActifs, long nbEnseignants, long nbMatieres,
                             List<Classe> classes, Map<Long, Long> effectifs) {
    }
}
