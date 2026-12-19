package ma.emsi.ecole.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/**
 * Table "admin" : ne contient que la colonne id, qui est à la fois
 * clé primaire et clé étrangère vers utilisateur(id).
 */
@Entity
@Table(name = "admin")
@PrimaryKeyJoinColumn(name = "id", foreignKey = @ForeignKey(name = "fk_admin_utilisateur"))
public class Admin extends Utilisateur {

    private static final long serialVersionUID = 1L;
    public static final String ROLE = "ADMIN";

    protected Admin() {
    }

    public Admin(String nom, String prenom, String email, String motDePasseHash) {
        super(nom, prenom, email, motDePasseHash);
    }

    @Override
    public String getRole() {
        return ROLE;
    }
}
