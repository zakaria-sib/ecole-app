package ma.emsi.ecole.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "etudiant",
        uniqueConstraints = @UniqueConstraint(name = "uk_etudiant_matricule", columnNames = "matricule"))
@PrimaryKeyJoinColumn(name = "id", foreignKey = @ForeignKey(name = "fk_etudiant_utilisateur"))
public class Etudiant extends Utilisateur {

    private static final long serialVersionUID = 1L;
    public static final String ROLE = "ETUDIANT";

    @Column(nullable = false, length = 20)
    private String matricule;

    @Column(name = "date_naissance")
    private LocalDate dateNaissance;

    // @ManyToOne est EAGER par défaut en JPA : on force LAZY
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "classe_id", foreignKey = @ForeignKey(name = "fk_etudiant_classe"))
    private Classe classe;

    /*
     * Côté inverse (la clé étrangère est dans la table note).
     * cascade ALL + orphanRemoval : les notes n'existent pas sans l'étudiant,
     * supprimer l'étudiant supprime ses notes.
     */
    @OneToMany(mappedBy = "etudiant", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Note> notes = new ArrayList<>();

    @OneToMany(mappedBy = "etudiant", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Absence> absences = new ArrayList<>();

    protected Etudiant() {
    }

    public Etudiant(String nom, String prenom, String email, String motDePasseHash,
                    String matricule, LocalDate dateNaissance) {
        super(nom, prenom, email, motDePasseHash);
        this.matricule = matricule;
        this.dateNaissance = dateNaissance;
    }

    @Override
    public String getRole() {
        return ROLE;
    }

    public void ajouterNote(Note note) {
        notes.add(note);
        note.setEtudiant(this);
    }

    public void ajouterAbsence(Absence absence) {
        absences.add(absence);
        absence.setEtudiant(this);
    }

    public String getMatricule() {
        return matricule;
    }

    public void setMatricule(String matricule) {
        this.matricule = matricule;
    }

    public LocalDate getDateNaissance() {
        return dateNaissance;
    }

    public void setDateNaissance(LocalDate dateNaissance) {
        this.dateNaissance = dateNaissance;
    }

    public Classe getClasse() {
        return classe;
    }

    public void setClasse(Classe classe) {
        this.classe = classe;
    }

    public List<Note> getNotes() {
        return notes;
    }

    public void setNotes(List<Note> notes) {
        this.notes = notes;
    }

    public List<Absence> getAbsences() {
        return absences;
    }

    public void setAbsences(List<Absence> absences) {
        this.absences = absences;
    }
}
