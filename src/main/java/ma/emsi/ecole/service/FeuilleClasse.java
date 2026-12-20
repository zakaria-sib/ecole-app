package ma.emsi.ecole.service;

import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.function.Function;

/**
 * Feuille d'une classe dans une matière, préparée pour les pages de l'enseignant.
 *  - getLignes()        : TOUS les étudiants (désactivés compris) -> moyennes, historique ;
 *  - getLignesActives() : seulement les comptes actifs -> formulaires de saisie.
 */
public final class FeuilleClasse {

    private final Long classeId;
    private final String classeNom;
    private final Long matiereId;
    private final String matiereCode;
    private final String matiereNom;
    private final List<LigneClasse> lignes;

    public FeuilleClasse(Long classeId, String classeNom, Long matiereId, String matiereCode, String matiereNom,
                         List<LigneClasse> lignes) {
        this.classeId = classeId;
        this.classeNom = classeNom;
        this.matiereId = matiereId;
        this.matiereCode = matiereCode;
        this.matiereNom = matiereNom;
        this.lignes = List.copyOf(lignes);
    }

    public List<LigneClasse> getLignesActives() {
        return lignes.stream().filter(LigneClasse::isActif).toList();
    }

    /** Moyenne de la classe dans la matière : moyenne des moyennes des étudiants notés (désactivés compris). */
    public Double getMoyenneMatiere() {
        return moyenneDe(LigneClasse::getMoyenneMatiere);
    }

    /** Moyenne générale de la classe (toutes matières, pondérée par les coefficients pour chaque étudiant). */
    public Double getMoyenneGenerale() {
        return moyenneDe(LigneClasse::getMoyenneGenerale);
    }

    public long getNbSansNote() {
        return lignes.stream().filter(l -> l.getMoyenneMatiere() == null).count();
    }

    // La colonne à moyenner est passée en paramètre (référence de méthode -> Function)
    private Double moyenneDe(Function<LigneClasse, Double> colonne) {
        OptionalDouble moyenne = lignes.stream()
                .map(colonne)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average();
        return moyenne.isPresent() ? moyenne.getAsDouble() : null;
    }

    public Long getClasseId() {
        return classeId;
    }

    public String getClasseNom() {
        return classeNom;
    }

    public Long getMatiereId() {
        return matiereId;
    }

    public String getMatiereCode() {
        return matiereCode;
    }

    public String getMatiereNom() {
        return matiereNom;
    }

    public List<LigneClasse> getLignes() {
        return lignes;
    }
}
