package ma.emsi.ecole.service;

import ma.emsi.ecole.entity.Absence;

import java.util.List;

/**
 * Bulletin d'un étudiant, préparé en UNE transaction, puis lu par la page et par l'export CSV.
 * Les absences sont des entités dont la matière a été chargée (JOIN FETCH) : lisibles après fermeture de l'EM.
 */
public final class Bulletin {

    private final String nom;
    private final String prenom;
    private final String matricule;
    private final String classe;                 // null si l'étudiant n'a pas de classe
    private final List<LigneBulletin> lignes;
    private final Double moyenneGenerale;        // null si aucune note
    private final List<Absence> absences;

    public Bulletin(String nom, String prenom, String matricule, String classe, List<LigneBulletin> lignes,
                    Double moyenneGenerale, List<Absence> absences) {
        this.nom = nom;
        this.prenom = prenom;
        this.matricule = matricule;
        this.classe = classe;
        this.lignes = List.copyOf(lignes);
        this.moyenneGenerale = moyenneGenerale;
        this.absences = List.copyOf(absences);
    }

    public long getNbAbsencesNonJustifiees() {
        return absences.stream().filter(a -> !a.isJustifiee()).count();
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getMatricule() {
        return matricule;
    }

    public String getClasse() {
        return classe;
    }

    public List<LigneBulletin> getLignes() {
        return lignes;
    }

    public Double getMoyenneGenerale() {
        return moyenneGenerale;
    }

    public List<Absence> getAbsences() {
        return absences;
    }
}
