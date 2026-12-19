package ma.emsi.ecole.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "classe",
        uniqueConstraints = @UniqueConstraint(name = "uk_classe_nom", columnNames = "nom"))
public class Classe implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String nom;          // ex. "4IIR-G1"

    @Column(length = 30)
    private String niveau;       // ex. "4ème année"

    @Column(length = 60)
    private String filiere;      // ex. "IIR"

    // Pas de cascade : supprimer une classe ne doit pas supprimer ses étudiants
    @OneToMany(mappedBy = "classe")
    private List<Etudiant> etudiants = new ArrayList<>();

    // Relation unidirectionnelle (Matiere ne connaît pas ses classes)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "classe_matiere",
            joinColumns = @JoinColumn(name = "classe_id"),
            inverseJoinColumns = @JoinColumn(name = "matiere_id"))
    private List<Matiere> matieres = new ArrayList<>();

    protected Classe() {
    }

    public Classe(String nom, String niveau, String filiere) {
        this.nom = nom;
        this.niveau = niveau;
        this.filiere = filiere;
    }

    public void ajouterEtudiant(Etudiant etudiant) {
        etudiants.add(etudiant);
        etudiant.setClasse(this);
    }

    public void ajouterMatiere(Matiere matiere) {
        if (!matieres.contains(matiere)) {
            matieres.add(matiere);
        }
    }

    public void retirerMatiere(Matiere matiere) {
        matieres.remove(matiere);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getNiveau() {
        return niveau;
    }

    public void setNiveau(String niveau) {
        this.niveau = niveau;
    }

    public String getFiliere() {
        return filiere;
    }

    public void setFiliere(String filiere) {
        this.filiere = filiere;
    }

    public List<Etudiant> getEtudiants() {
        return etudiants;
    }

    public void setEtudiants(List<Etudiant> etudiants) {
        this.etudiants = etudiants;
    }

    public List<Matiere> getMatieres() {
        return matieres;
    }

    public void setMatieres(List<Matiere> matieres) {
        this.matieres = matieres;
    }

    @Override
    public String toString() {
        return "Classe{id=" + id + ", nom='" + nom + "'}";
    }
}
