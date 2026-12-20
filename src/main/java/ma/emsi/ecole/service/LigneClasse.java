package ma.emsi.ecole.service;

/**
 * Une ligne de la feuille d'une (classe, matière) : un étudiant, ses notes dans la matière, ses moyennes.
 * null = pas de note / pas de moyenne.
 */
public final class LigneClasse {

    private final Long etudiantId;
    private final String matricule;
    private final String nom;
    private final String prenom;
    private final boolean actif;
    private final Double controle;
    private final Double examen;
    private final Double moyenneMatiere;
    private final Double moyenneGenerale;

    public LigneClasse(Long etudiantId, String matricule, String nom, String prenom, boolean actif,
                       Double controle, Double examen, Double moyenneMatiere, Double moyenneGenerale) {
        this.etudiantId = etudiantId;
        this.matricule = matricule;
        this.nom = nom;
        this.prenom = prenom;
        this.actif = actif;
        this.controle = controle;
        this.examen = examen;
        this.moyenneMatiere = moyenneMatiere;
        this.moyenneGenerale = moyenneGenerale;
    }

    public Long getEtudiantId() {
        return etudiantId;
    }

    public String getMatricule() {
        return matricule;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public boolean isActif() {
        return actif;
    }

    public Double getControle() {
        return controle;
    }

    public Double getExamen() {
        return examen;
    }

    public Double getMoyenneMatiere() {
        return moyenneMatiere;
    }

    public Double getMoyenneGenerale() {
        return moyenneGenerale;
    }
}
