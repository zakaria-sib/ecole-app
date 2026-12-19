package ma.emsi.ecole.entity;

/** Type d'évaluation ; le poids sert au calcul de la moyenne d'une matière. */
public enum TypeNote {
    CONTROLE(0.4),
    EXAMEN(0.6);

    private final double poids;

    TypeNote(double poids) {
        this.poids = poids;
    }

    public double getPoids() {
        return poids;
    }
}
