package ma.emsi.ecole.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.Hibernate;

import java.io.Serializable;

/**
 * Racine de la hiérarchie des utilisateurs.
 * Stratégie JOINED : une table "utilisateur" pour les champs communs
 * + une table par sous-classe (admin, enseignant, etudiant) qui partage la même clé primaire.
 * Serializable : l'utilisateur connecté sera stocké en session HTTP.
 */
@Entity
@Table(name = "utilisateur",
        uniqueConstraints = @UniqueConstraint(name = "uk_utilisateur_email", columnNames = "email"))
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Utilisateur implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nom;

    @Column(nullable = false, length = 60)
    private String prenom;

    @Column(nullable = false, length = 120)
    private String email;

    // Uniquement l'empreinte BCrypt (60 caractères), jamais le mot de passe en clair
    @Column(name = "mot_de_passe_hash", nullable = false, length = 60)
    private String motDePasseHash;

    @Column(nullable = false)
    private boolean actif = true;

    /** Constructeur sans argument exigé par JPA. */
    protected Utilisateur() {
    }

    protected Utilisateur(String nom, String prenom, String email, String motDePasseHash) {
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.motDePasseHash = motDePasseHash;
    }

    /** Polymorphisme : chaque sous-classe renvoie son rôle (ADMIN, ENSEIGNANT, ETUDIANT). */
    public abstract String getRole();

    public String getNomComplet() {
        return prenom + " " + nom;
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

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMotDePasseHash() {
        return motDePasseHash;
    }

    public void setMotDePasseHash(String motDePasseHash) {
        this.motDePasseHash = motDePasseHash;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    /**
     * Égalité par id, héritée par Admin, Enseignant et Etudiant.
     * Même classe exigée (Hibernate.getClass "déballe" les proxys) ; jamais par email, qui est modifiable.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) {
            return false;
        }
        Long autreId = ((Utilisateur) o).getId();
        return getId() != null && getId().equals(autreId);
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }

    // Le hash n'apparaît jamais dans toString (donc jamais dans les logs)
    @Override
    public String toString() {
        return getClass().getSimpleName() + "{id=" + id + ", email='" + email + "', role=" + getRole() + "}";
    }
}
