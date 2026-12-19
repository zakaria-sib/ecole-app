package ma.emsi.ecole.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "enseignant")
@PrimaryKeyJoinColumn(name = "id", foreignKey = @ForeignKey(name = "fk_enseignant_utilisateur"))
public class Enseignant extends Utilisateur {

    private static final long serialVersionUID = 1L;
    public static final String ROLE = "ENSEIGNANT";

    @Column(length = 100)
    private String specialite;

    /*
     * Côté PROPRIÉTAIRE de la relation (il définit la table de jointure).
     * Matiere.enseignants est le côté inverse (mappedBy = "matieres").
     * Set et non List : une List sans index est un "bag" pour Hibernate
     * (retirer 1 élément = DELETE de toutes les lignes puis ré-INSERT ; 2 bags en JOIN FETCH = exception).
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "enseignant_matiere",
            joinColumns = @JoinColumn(name = "enseignant_id"),
            inverseJoinColumns = @JoinColumn(name = "matiere_id"))
    @OrderBy("code ASC")
    private Set<Matiere> matieres = new HashSet<>();

    protected Enseignant() {
    }

    public Enseignant(String nom, String prenom, String email, String motDePasseHash, String specialite) {
        super(nom, prenom, email, motDePasseHash);
        this.specialite = specialite;
    }

    @Override
    public String getRole() {
        return ROLE;
    }

    /** Maintient les deux côtés de la relation bidirectionnelle en mémoire. */
    public void ajouterMatiere(Matiere matiere) {
        if (matieres.add(matiere)) {          // add renvoie false si déjà présente
            matiere.getEnseignants().add(this);
        }
    }

    public void retirerMatiere(Matiere matiere) {
        matieres.remove(matiere);
        matiere.getEnseignants().remove(this);
    }

    public String getSpecialite() {
        return specialite;
    }

    public void setSpecialite(String specialite) {
        this.specialite = specialite;
    }

    public Set<Matiere> getMatieres() {
        return matieres;
    }

    public void setMatieres(Set<Matiere> matieres) {
        this.matieres = matieres;
    }
}
