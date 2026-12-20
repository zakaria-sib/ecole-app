package ma.emsi.ecole.service;

import java.util.List;

/** Données du tableau de bord administrateur (objet immuable lu par la JSP). */
public final class TableauDeBord {

    private final long nbEtudiants;
    private final long nbEtudiantsActifs;
    private final long nbEnseignants;
    private final long nbClasses;
    private final long nbMatieres;
    private final List<StatistiquesClasse> classes;

    public TableauDeBord(long nbEtudiants, long nbEtudiantsActifs, long nbEnseignants,
                         long nbClasses, long nbMatieres, List<StatistiquesClasse> classes) {
        this.nbEtudiants = nbEtudiants;
        this.nbEtudiantsActifs = nbEtudiantsActifs;
        this.nbEnseignants = nbEnseignants;
        this.nbClasses = nbClasses;
        this.nbMatieres = nbMatieres;
        this.classes = List.copyOf(classes);
    }

    public long getNbEtudiants() {
        return nbEtudiants;
    }

    public long getNbEtudiantsActifs() {
        return nbEtudiantsActifs;
    }

    public long getNbEnseignants() {
        return nbEnseignants;
    }

    public long getNbClasses() {
        return nbClasses;
    }

    public long getNbMatieres() {
        return nbMatieres;
    }

    public List<StatistiquesClasse> getClasses() {
        return classes;
    }
}
