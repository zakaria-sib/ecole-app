package ma.emsi.ecole.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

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
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "enseignant_matiere",
            joinColumns = @JoinColumn(name = "enseignant_id"),
            inverseJoinColumns = @JoinColumn(name = "matiere_id"))
    private List<Matiere> matieres = new ArrayList<>();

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
        if (!matieres.contains(matiere)) {
            matieres.add(matiere);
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

    public List<Matiere> getMatieres() {
        return matieres;
    }

    public void setMatieres(List<Matiere> matieres) {
        this.matieres = matieres;
    }
}
