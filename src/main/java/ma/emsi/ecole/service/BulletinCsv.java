package ma.emsi.ecole.service;

import ma.emsi.ecole.entity.Absence;
import ma.emsi.ecole.util.Csv;

import java.io.IOException;
import java.io.Writer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Écriture du bulletin au format CSV dans n'importe quel Writer (java.io, comme au TP sur les fichiers) :
 * la réponse HTTP en production, un StringWriter dans les tests. Le flux n'est pas fermé ici :
 * c'est à celui qui l'a ouvert de le fermer (try-with-resources dans la servlet).
 */
public final class BulletinCsv {

    private static final DateTimeFormatter DATE_FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private BulletinCsv() {
    }

    public static void ecrire(Bulletin bulletin, Writer sortie) throws IOException {
        sortie.write(Csv.BOM);                                   // UTF-8 reconnu par Excel
        sortie.write(Csv.ligne(Csv.texte("Bulletin de notes"), Csv.texte(LocalDate.now().format(DATE_FR))));
        sortie.write(Csv.ligne(Csv.texte("Étudiant"), Csv.texte(bulletin.getNom()), Csv.texte(bulletin.getPrenom())));
        sortie.write(Csv.ligne(Csv.texte("Matricule"), Csv.texte(bulletin.getMatricule())));
        sortie.write(Csv.ligne(Csv.texte("Classe"), Csv.texte(bulletin.getClasse())));
        sortie.write(Csv.FIN_LIGNE);

        sortie.write(Csv.ligne("Code", "Matière", "Coefficient", "Contrôle", "Examen", "Moyenne"));
        for (LigneBulletin l : bulletin.getLignes()) {
            sortie.write(Csv.ligne(Csv.texte(l.getCode()), Csv.texte(l.getNom()), Csv.nombre(l.getCoefficient()),
                    Csv.nombre(l.getControle()), Csv.nombre(l.getExamen()), Csv.nombre(l.getMoyenne())));
        }
        sortie.write(Csv.ligne("Moyenne générale", "", "", "", "", Csv.nombre(bulletin.getMoyenneGenerale())));
        sortie.write(Csv.FIN_LIGNE);

        sortie.write(Csv.ligne("Absences", String.valueOf(bulletin.getAbsences().size()),
                "dont non justifiées", String.valueOf(bulletin.getNbAbsencesNonJustifiees())));
        sortie.write(Csv.ligne("Date", "Matière", "Justifiée", "Motif"));
        for (Absence a : bulletin.getAbsences()) {
            sortie.write(Csv.ligne(a.getDate().format(DATE_FR), Csv.texte(a.getMatiere().getCode()),
                    a.isJustifiee() ? "oui" : "non", Csv.texte(a.getMotif())));
        }
    }

    /**
     * Nom du fichier téléchargé : bulletin_<matricule>.csv. Le matricule est saisi par l'administration :
     * on ne garde que lettres, chiffres, '-' et '_' (pas de guillemet, ';', '/', retour à la ligne
     * qui casseraient l'en-tête Content-Disposition ou le chemin du fichier).
     */
    public static String nomFichier(String matricule) {
        String sur = matricule == null ? "" : matricule.replaceAll("[^A-Za-z0-9_-]", "_");
        return sur.isEmpty() ? "bulletin.csv" : "bulletin_" + sur + ".csv";
    }
}
