package ma.emsi.ecole.service;

/** Une matière du bulletin : notes de l'étudiant et moyenne (null = pas de note). */
public final class LigneBulletin {

    private final String code;
    private final String nom;
    private final double coefficient;
    private final Double controle;
    private final Double examen;
    private final Double moyenne;

    public LigneBulletin(String code, String nom, double coefficient, Double controle, Double examen, Double moyenne) {
        this.code = code;
        this.nom = nom;
        this.coefficient = coefficient;
        this.controle = controle;
        this.examen = examen;
        this.moyenne = moyenne;
    }

    public String getCode() {
        return code;
    }

    public String getNom() {
        return nom;
    }

    public double getCoefficient() {
        return coefficient;
    }

    public Double getControle() {
        return controle;
    }

    public Double getExamen() {
        return examen;
    }

    public Double getMoyenne() {
        return moyenne;
    }
}
