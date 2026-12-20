package ma.emsi.ecole.service;

/** Une ligne du tableau de bord : une classe, son effectif et sa moyenne (null si aucune note). */
public final class StatistiquesClasse {

    private final Long classeId;
    private final String nom;
    private final long nbEtudiants;
    private final Double moyenne;

    public StatistiquesClasse(Long classeId, String nom, long nbEtudiants, Double moyenne) {
        this.classeId = classeId;
        this.nom = nom;
        this.nbEtudiants = nbEtudiants;
        this.moyenne = moyenne;
    }

    public Long getClasseId() {
        return classeId;
    }

    public String getNom() {
        return nom;
    }

    public long getNbEtudiants() {
        return nbEtudiants;
    }

    public Double getMoyenne() {
        return moyenne;
    }
}
