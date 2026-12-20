package ma.emsi.ecole.service;

/** Un couple (classe, matière) sur lequel un enseignant a le droit de saisir. Objet immuable pour la vue. */
public final class Affectation {

    private final Long classeId;
    private final String classeNom;
    private final Long matiereId;
    private final String matiereCode;
    private final String matiereNom;
    private final long nbEtudiantsActifs;

    public Affectation(Long classeId, String classeNom, Long matiereId, String matiereCode, String matiereNom,
                       long nbEtudiantsActifs) {
        this.classeId = classeId;
        this.classeNom = classeNom;
        this.matiereId = matiereId;
        this.matiereCode = matiereCode;
        this.matiereNom = matiereNom;
        this.nbEtudiantsActifs = nbEtudiantsActifs;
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

    public long getNbEtudiantsActifs() {
        return nbEtudiantsActifs;
    }
}
