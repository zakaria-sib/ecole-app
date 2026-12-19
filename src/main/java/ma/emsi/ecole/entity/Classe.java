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
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.Hibernate;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    // Relation unidirectionnelle (Matiere ne connaît pas ses classes).
    // Set et non List : évite le "bag" Hibernate (voir Enseignant.matieres)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "classe_matiere",
            joinColumns = @JoinColumn(name = "classe_id"),
            inverseJoinColumns = @JoinColumn(name = "matiere_id"))
    @OrderBy("code ASC")
    private Set<Matiere> matieres = new HashSet<>();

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
        matieres.add(matiere);   // Set : un doublon est ignoré (grâce à equals/hashCode de Matiere)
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

    public Set<Matiere> getMatieres() {
        return matieres;
    }

    public void setMatieres(Set<Matiere> matieres) {
        this.matieres = matieres;
    }

    /**
     * Égalité par identifiant (modèle JPA) : deux objets représentent la même ligne
     * s'ils sont de la même classe (proxy Hibernate compris) et ont le même id non nul.
     * On n'utilise PAS le nom : il est modifiable, et un hashCode qui change casse un HashSet.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) {
            return false;
        }
        // getId() et non o.id : sur un proxy non initialisé, seul le getter renvoie l'identifiant
        Long autreId = ((Classe) o).getId();
        return getId() != null && getId().equals(autreId);
    }

    /** Constant par classe : ne change pas quand l'id est attribué au persist. */
    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }

    @Override
    public String toString() {
        return "Classe{id=" + id + ", nom='" + nom + "'}";
    }
}
