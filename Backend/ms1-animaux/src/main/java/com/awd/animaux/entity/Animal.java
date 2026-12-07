package com.awd.animaux.entity;

import com.awd.animaux.common.exception.ConflitMetierException;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Identité d'un animal. Animal porte le statut ; sa fiche de présentation, ses photos
 * et son historique lui sont rattachés (composition : supprimer l'animal supprime le reste).
 */
@Entity
@Table(name = "animal")
public class Animal {

    public static final int MAX_PHOTOS = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Espece espece;

    @Column(length = 60)
    private String race;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Sexe sexe;

    private LocalDate dateNaissance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Taille taille;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutAnimal statut;

    @Column(nullable = false)
    private LocalDate dateArrivee;

    /** Fiche de présentation (relation 1-1, la clé étrangère animal_id est dans la table fiche). */
    @OneToOne(mappedBy = "animal", cascade = CascadeType.ALL, orphanRemoval = true)
    private Fiche fiche;

    @OneToMany(mappedBy = "animal", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateAjout ASC, id ASC")
    private List<Photo> photos = new ArrayList<>();

    @OneToMany(mappedBy = "animal", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateChangement ASC, id ASC")
    private List<HistoriqueStatut> historique = new ArrayList<>();

    protected Animal() {
        // pour JPA
    }

    /** Crée un animal : statut DISPONIBLE, fiche non publiée et première ligne d'historique. */
    public static Animal nouveau(String nom, Espece espece, Sexe sexe, Taille taille, LocalDate dateArrivee) {
        Animal a = new Animal();
        a.nom = nom;
        a.espece = espece;
        a.sexe = sexe;
        a.taille = taille;
        a.dateArrivee = dateArrivee != null ? dateArrivee : LocalDate.now();
        a.statut = StatutAnimal.DISPONIBLE;
        a.fiche = new Fiche(a, null, 3, false, false, null);
        a.historique.add(new HistoriqueStatut(a, null, StatutAnimal.DISPONIBLE, "CREATION", "Arrivée au refuge"));
        return a;
    }

    // ---------- règles métier ----------

    public boolean transitionAutorisee(StatutAnimal cible) {
        return statut.peutPasserA(cible);
    }

    /**
     * Change le statut si la transition est autorisée et écrit l'historique.
     * @return la ligne d'historique créée
     * @throws ConflitMetierException si la transition est interdite (409)
     */
    public HistoriqueStatut changerStatut(StatutAnimal nouveau, String origine, String motif) {
        if (!transitionAutorisee(nouveau)) {
            throw new ConflitMetierException("Transition interdite : " + statut + " → " + nouveau);
        }
        HistoriqueStatut ligne = new HistoriqueStatut(this, statut, nouveau, origine, motif);
        historique.add(ligne);
        statut = nouveau;
        return ligne;
    }

    /** Le catalogue public n'affiche pas les animaux déjà adoptés. */
    public boolean estVisiblePublic() {
        return statut != StatutAnimal.ADOPTE;
    }

    /** Une fiche ne peut être supprimée que si elle n'a jamais changé de statut (saisie par erreur). */
    public boolean estSupprimable() {
        return historique.size() <= 1;
    }

    /**
     * Publie la fiche dans le catalogue public.
     * @throws ConflitMetierException si la fiche est incomplète : sans description ou sans photo (409)
     */
    public void publierFiche() {
        if (fiche.getDescription() == null || fiche.getDescription().isBlank()) {
            throw new ConflitMetierException("La fiche doit avoir une description pour être publiée");
        }
        if (photos.isEmpty()) {
            throw new ConflitMetierException("La fiche doit avoir au moins une photo pour être publiée");
        }
        fiche.publier();
    }

    public void retirerFiche() {
        fiche.retirer();
    }

    public Photo ajouterPhoto(String url, boolean principale) {
        if (photos.size() >= MAX_PHOTOS) {
            throw new ConflitMetierException("Un animal a au maximum " + MAX_PHOTOS + " photos");
        }
        boolean devientPrincipale = principale || photos.isEmpty();
        if (devientPrincipale) {
            photos.forEach(p -> p.setPrincipale(false));
        }
        Photo photo = new Photo(this, url, devientPrincipale);
        photos.add(photo);
        return photo;
    }

    public void retirerPhoto(Photo photo) {
        photos.remove(photo);
        if (photo.isPrincipale() && !photos.isEmpty()) {
            photos.get(0).setPrincipale(true);
        }
    }

    /** Date du passage à ADOPTE, si l'animal a été adopté. */
    public LocalDateTime dateAdoption() {
        return historique.stream()
                .filter(h -> h.getNouveauStatut() == StatutAnimal.ADOPTE)
                .map(HistoriqueStatut::getDateChangement)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    /**
     * Modification hors statut (PUT /api/animaux/{id}). Même signature qu'avant : le service ne change pas.
     * Les champs descriptifs sont transmis à la fiche ; ses besoins particuliers sont conservés.
     */
    public void modifier(String nom, Espece espece, String race, Sexe sexe, LocalDate dateNaissance, Taille taille,
                         String description, int niveauEnergie, boolean ententeEnfants,
                         boolean ententeAutresAnimaux, LocalDate dateArrivee) {
        this.nom = nom;
        this.espece = espece;
        this.race = race;
        this.sexe = sexe;
        this.dateNaissance = dateNaissance;
        this.taille = taille;
        if (dateArrivee != null) {
            this.dateArrivee = dateArrivee;
        }
        fiche.mettreAJour(description, niveauEnergie, ententeEnfants, ententeAutresAnimaux,
                fiche.getBesoinsParticuliers());
    }

    // ---------- accesseurs ----------

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public Espece getEspece() { return espece; }
    public String getRace() { return race; }
    public Sexe getSexe() { return sexe; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public Taille getTaille() { return taille; }
    public StatutAnimal getStatut() { return statut; }
    public LocalDate getDateArrivee() { return dateArrivee; }
    public Fiche getFiche() { return fiche; }
    public List<Photo> getPhotos() { return Collections.unmodifiableList(photos); }
    public List<HistoriqueStatut> getHistorique() { return Collections.unmodifiableList(historique); }

    // Lus dans la fiche : le mapper et les événements continuent d'appeler les mêmes méthodes.
    public String getDescription() { return fiche.getDescription(); }
    public int getNiveauEnergie() { return fiche.getNiveauEnergie(); }
    public boolean isEntenteEnfants() { return fiche.isEntenteEnfants(); }
    public boolean isEntenteAutresAnimaux() { return fiche.isEntenteAutresAnimaux(); }
}