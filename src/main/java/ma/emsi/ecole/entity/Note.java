package ma.emsi.ecole.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.Check;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Une seule note par (étudiant, matière, type) : contrainte d'unicité en base.
 * La plage [0, 20] est vérifiée dans le service (NoteInvalideException)
 * ET par une contrainte CHECK en base (défense en profondeur).
 */
@Entity
@Table(name = "note",
        uniqueConstraints = @UniqueConstraint(name = "uk_note_etudiant_matiere_type",
                columnNames = {"etudiant_id", "matiere_id", "type_note"}))
@Check(constraints = "valeur >= 0 AND valeur <= 20")
public class Note implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private double valeur;

    // STRING plutôt que ORDINAL : réordonner l'enum ne corrompt pas les données
    @Enumerated(EnumType.STRING)
    @Column(name = "type_note", nullable = false, length = 10)
    private TypeNote type;

    @Column(name = "date_saisie", nullable = false)
    private LocalDateTime dateSaisie;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", foreignKey = @ForeignKey(name = "fk_note_etudiant"))
    private Etudiant etudiant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matiere_id", foreignKey = @ForeignKey(name = "fk_note_matiere"))
    private Matiere matiere;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enseignant_id", foreignKey = @ForeignKey(name = "fk_note_enseignant"))
    private Enseignant enseignant;

    protected Note() {
    }

    public Note(double valeur, TypeNote type, Matiere matiere, Enseignant enseignant) {
        this.valeur = valeur;
        this.type = type;
        this.matiere = matiere;
        this.enseignant = enseignant;
        this.dateSaisie = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public double getValeur() {
        return valeur;
    }

    public void setValeur(double valeur) {
        this.valeur = valeur;
    }

    public TypeNote getType() {
        return type;
    }

    public void setType(TypeNote type) {
        this.type = type;
    }

    public LocalDateTime getDateSaisie() {
        return dateSaisie;
    }

    public void setDateSaisie(LocalDateTime dateSaisie) {
        this.dateSaisie = dateSaisie;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public void setEtudiant(Etudiant etudiant) {
        this.etudiant = etudiant;
    }

    public Matiere getMatiere() {
        return matiere;
    }

    public void setMatiere(Matiere matiere) {
        this.matiere = matiere;
    }

    public Enseignant getEnseignant() {
        return enseignant;
    }

    public void setEnseignant(Enseignant enseignant) {
        this.enseignant = enseignant;
    }

    @Override
    public String toString() {
        return "Note{id=" + id + ", valeur=" + valeur + ", type=" + type + "}";
    }
}
