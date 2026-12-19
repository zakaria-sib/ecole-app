package ma.emsi.ecole.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.Hibernate;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "matiere",
        uniqueConstraints = @UniqueConstraint(name = "uk_matiere_code", columnNames = "code"))
public class Matiere implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String code;         // ex. "JAVA"

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false)
    private double coefficient;

    // Côté inverse : la table de jointure est décrite dans Enseignant.matieres
    @ManyToMany(mappedBy = "matieres")
    private Set<Enseignant> enseignants = new HashSet<>();

    protected Matiere() {
    }

    public Matiere(String code, String nom, double coefficient) {
        this.code = code;
        this.nom = nom;
        this.coefficient = coefficient;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public double getCoefficient() {
        return coefficient;
    }

    public void setCoefficient(double coefficient) {
        this.coefficient = coefficient;
    }

    public Set<Enseignant> getEnseignants() {
        return enseignants;
    }

    public void setEnseignants(Set<Enseignant> enseignants) {
        this.enseignants = enseignants;
    }

    /** Égalité par id (même modèle que Classe) ; jamais par code, qui est modifiable. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) {
            return false;
        }
        Long autreId = ((Matiere) o).getId();
        return getId() != null && getId().equals(autreId);
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }

    @Override
    public String toString() {
        return "Matiere{id=" + id + ", code='" + code + "'}";
    }
}
