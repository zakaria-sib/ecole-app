package ma.emsi.ecole.service;

import jakarta.persistence.EntityManager;
import ma.emsi.ecole.dao.EnseignantDao;
import ma.emsi.ecole.dao.EtudiantDao;
import ma.emsi.ecole.dao.MatiereDao;
import ma.emsi.ecole.dao.NoteDao;
import ma.emsi.ecole.entity.Enseignant;
import ma.emsi.ecole.entity.Etudiant;
import ma.emsi.ecole.entity.Matiere;
import ma.emsi.ecole.entity.Note;
import ma.emsi.ecole.entity.TypeNote;
import ma.emsi.ecole.exception.AccesRefuseException;
import ma.emsi.ecole.exception.DonneeInvalideException;
import ma.emsi.ecole.util.TransactionUtil;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class NoteService {

    /**
     * Saisie (ou correction) d'une note par un enseignant.
     * S'il existe déjà une note pour (étudiant, matière, type), sa valeur est mise à jour.
     */
    public Note saisirNote(Long enseignantId, Long etudiantId, Long matiereId, TypeNote type, Double valeur) {
        Validation.note(valeur);                          // NoteInvalideException avant tout accès base
        exigerType(type);
        return TransactionUtil.executer(em -> {
            Etudiant etudiant = new EtudiantDao(em).getById(etudiantId);
            if (etudiant.getClasse() == null) {
                throw new AccesRefuseException("Cet étudiant n'est affecté à aucune classe.");
            }
            Long classeId = etudiant.getClasse().getId();
            DroitsSaisie.verifier(em, enseignantId, classeId, matiereId);
            DroitsSaisie.verifierEtudiant(etudiant, classeId);      // refuse un compte désactivé
            return enregistrer(em, etudiant, matiereId, enseignantId, type, valeur);
        });
    }

    /**
     * Saisie groupée depuis le formulaire "une case par étudiant".
     * notesParEtudiant : id étudiant -> valeur (null = case laissée vide, ignorée).
     * Tout ou rien : une seule note invalide et AUCUNE n'est enregistrée.
     * @return le nombre de notes enregistrées
     */
    public int saisirNotesClasse(Long enseignantId, Long classeId, Long matiereId, TypeNote type,
                                 Map<Long, Double> notesParEtudiant) {
        exigerType(type);
        // 1) Validation de toutes les valeurs saisies, avant toute écriture
        notesParEtudiant.values().stream()
                .filter(Objects::nonNull)
                .forEach(Validation::note);

        return TransactionUtil.executer(em -> {
            DroitsSaisie.verifier(em, enseignantId, classeId, matiereId);

            // 2) Les ids reçus doivent tous être des étudiants ACTIFS de la classe
            //    (le formulaire n'en propose pas d'autres : sinon, il a été falsifié)
            Set<Long> idsAutorises = new EtudiantDao(em).findByClasse(classeId).stream()
                    .filter(Etudiant::isActif)
                    .map(Etudiant::getId)
                    .collect(Collectors.toSet());
            if (!idsAutorises.containsAll(notesParEtudiant.keySet())) {
                throw new AccesRefuseException("Un des étudiants n'est pas un étudiant actif de cette classe.");
            }

            // 3) Enregistrement (le cache de premier niveau évite de recharger les entités déjà lues)
            int nb = 0;
            for (Map.Entry<Long, Double> saisie : notesParEtudiant.entrySet()) {
                if (saisie.getValue() != null) {
                    Etudiant etudiant = new EtudiantDao(em).getById(saisie.getKey());
                    enregistrer(em, etudiant, matiereId, enseignantId, type, saisie.getValue());
                    nb++;
                }
            }
            return nb;
        });
    }

    /** Relevé de notes d'un étudiant (matière chargée avec chaque note). */
    public List<Note> notesEtudiant(Long etudiantId) {
        return TransactionUtil.executer(em -> {
            new EtudiantDao(em).getById(etudiantId);
            return new NoteDao(em).findByEtudiant(etudiantId);
        });
    }

    /** Notes existantes d'une classe dans une matière, pour pré-remplir le formulaire de saisie. */
    public List<Note> notesClasseMatiere(Long classeId, Long matiereId) {
        return TransactionUtil.executer(em -> new NoteDao(em).findByClasseEtMatiere(classeId, matiereId));
    }

    // Insertion ou mise à jour ; appelée DANS une transaction déjà ouverte
    private Note enregistrer(EntityManager em, Etudiant etudiant, Long matiereId, Long enseignantId,
                             TypeNote type, double valeur) {
        NoteDao noteDao = new NoteDao(em);
        Enseignant enseignant = new EnseignantDao(em).getById(enseignantId);
        return noteDao.findByEtudiantMatiereType(etudiant.getId(), matiereId, type)
                .map(existante -> {
                    // Entité managée : il suffit de la modifier, le commit fera l'UPDATE (dirty checking)
                    existante.setValeur(valeur);
                    existante.setEnseignant(enseignant);
                    existante.setDateSaisie(LocalDateTime.now());
                    return existante;
                })
                .orElseGet(() -> {
                    Matiere matiere = new MatiereDao(em).getById(matiereId);
                    Note note = new Note(valeur, type, matiere, enseignant);
                    etudiant.ajouterNote(note);
                    return noteDao.save(note);
                });
    }

    private void exigerType(TypeNote type) {
        if (type == null) {
            throw new DonneeInvalideException("Le type de note (contrôle ou examen) est obligatoire.");
        }
    }
}
