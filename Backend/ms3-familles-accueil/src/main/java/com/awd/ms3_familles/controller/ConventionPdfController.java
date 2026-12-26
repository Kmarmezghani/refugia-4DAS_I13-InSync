package com.awd.ms3_familles.controller;

import com.awd.ms3_familles.Client.AnimalClient;
import com.awd.ms3_familles.entity.FamilleAccueil;
import com.awd.ms3_familles.entity.Placement;
import com.awd.ms3_familles.repository.PlacementRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@RestController
@RequestMapping("/api/placements")
public class ConventionPdfController {

    private static final DateTimeFormatter DATE_FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Color VERT_REFUGIA = new Color(34, 87, 68);
    private static final Color FOND_DOUX = new Color(242, 246, 244);
    private static final Color BORDURE = new Color(210, 220, 215);

    private final PlacementRepository placementRepository;
    private final AnimalClient animalClient;

    public ConventionPdfController(PlacementRepository placementRepository, AnimalClient animalClient) {
        this.placementRepository = placementRepository;
        this.animalClient = animalClient;
    }

    @GetMapping(value = "/{id}/convention", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONNEL', 'CLIENT')")
    public ResponseEntity<byte[]> genererConvention(@PathVariable Long id, Authentication auth) {
        Placement p = placementRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Placement introuvable : " + id));

        // Un CLIENT ne peut télécharger que les conventions de sa propre famille
        boolean estStaff = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_PERSONNEL"));
        if (!estStaff) {
            String subject = auth.getPrincipal() instanceof Jwt jwt ? jwt.getSubject() : null;
            if (subject == null || !subject.equals(p.getFamille().getKeycloakId())) {
                throw new AccessDeniedException("Vous ne pouvez consulter que les conventions de votre propre famille.");
            }
        }

        // Récupère les infos de l'animal depuis MS1 (avec repli gracieux si MS1 est indisponible)
        Map<String, Object> animal = null;
        try {
            animal = animalClient.getAnimalById(p.getAnimalId());
        } catch (Exception ignored) {
            // MS1 indisponible : on génère quand même la convention avec l'identifiant de l'animal
        }

        byte[] pdf = construirePdf(p, animal);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"convention-accueil-" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    private byte[] construirePdf(Placement p, Map<String, Object> animal) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 42, 42, 36, 36);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Font fTitre = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 17, Color.WHITE);
        Font fSousTitre = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(225, 238, 232));
        Font fSection = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, VERT_REFUGIA);
        Font fLabel = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, new Color(60, 70, 66));
        Font fTexte = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, Color.DARK_GRAY);
        Font fNote = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8.5f, Color.GRAY);

        // Bandeau d'en-tête
        PdfPTable bandeau = new PdfPTable(1);
        bandeau.setWidthPercentage(100);
        PdfPCell headerCell = new PdfPCell();
        headerCell.setBackgroundColor(VERT_REFUGIA);
        headerCell.setBorder(Rectangle.NO_BORDER);
        headerCell.setPadding(16);
        headerCell.addElement(new Paragraph("REFUGIA - CONVENTION DE FAMILLE D'ACCUEIL", fTitre));
        Paragraph ref = new Paragraph(
                "Reference : REF-PL-" + p.getId() + "   |   Editee le " + LocalDate.now().format(DATE_FR),
                fSousTitre);
        ref.setSpacingBefore(4);
        headerCell.addElement(ref);
        bandeau.addCell(headerCell);
        bandeau.setSpacingAfter(16);
        doc.add(bandeau);

        // 1. Famille d'accueil
        FamilleAccueil f = p.getFamille();
        doc.add(sectionTitre("1. Famille d'accueil", fSection));
        PdfPTable tFamille = tableauInfos();
        ajouterLigne(tFamille, "Nom complet", texte(f.getNom()), fLabel, fTexte);
        ajouterLigne(tFamille, "Email", texte(f.getEmail()), fLabel, fTexte);
        ajouterLigne(tFamille, "Telephone", texte(f.getTelephone()), fLabel, fTexte);
        ajouterLigne(tFamille, "Adresse", texte(f.getAdresse()), fLabel, fTexte);
        ajouterLigne(tFamille, "Capacite d'accueil", f.getCapacite() + " animal(aux)", fLabel, fTexte);
        doc.add(tFamille);

        // 2. Animal confié (données MS1)
        doc.add(sectionTitre("2. Animal confie", fSection));
        PdfPTable tAnimal = tableauInfos();
        ajouterLigne(tAnimal, "Identifiant refuge", "#" + p.getAnimalId(), fLabel, fTexte);
        ajouterLigne(tAnimal, "Nom", champ(animal, "nom", "Animal n°" + p.getAnimalId()), fLabel, fTexte);
        ajouterLigne(tAnimal, "Espece", champ(animal, "espece", "Non renseignee"), fLabel, fTexte);
        String race = champ(animal, "race", null);
        if (race != null) {
            ajouterLigne(tAnimal, "Race", race, fLabel, fTexte);
        }
        doc.add(tAnimal);

        // 3. Conditions du placement
        doc.add(sectionTitre("3. Conditions du placement", fSection));
        PdfPTable tPlacement = tableauInfos();
        ajouterLigne(tPlacement, "Date de debut", date(p.getDateDebut()), fLabel, fTexte);
        ajouterLigne(tPlacement, "Date de fin prevue", date(p.getDateFinPrevue()), fLabel, fTexte);
        if (p.getDateFinReelle() != null) {
            ajouterLigne(tPlacement, "Date de fin reelle", date(p.getDateFinReelle()), fLabel, fTexte);
        }
        ajouterLigne(tPlacement, "Statut actuel", p.getStatut().name(), fLabel, fTexte);
        if (p.getIssue() != null) {
            ajouterLigne(tPlacement, "Issue du placement", p.getIssue().name(), fLabel, fTexte);
        }
        if (p.getNotes() != null && !p.getNotes().isBlank()) {
            ajouterLigne(tPlacement, "Notes & consignes", p.getNotes(), fLabel, fTexte);
        }
        doc.add(tPlacement);

        // 4. Engagements
        doc.add(sectionTitre("4. Engagements des parties", fSection));
        Paragraph clauses = new Paragraph(
                "- La famille d'accueil s'engage a offrir un environnement sur, bienveillant et adapte a l'animal pendant toute la duree du placement.\n"
                        + "- L'animal reste la propriete exclusive du refuge Refugia durant l'accueil temporaire ; toute cession ou adoption s'effectue uniquement via le refuge.\n"
                        + "- Les frais veterinaires valides par le refuge sont pris en charge par Refugia. En cas d'urgence medicale ou de changement de situation, la famille previent le refuge sans delai.\n"
                        + "- A l'issue de la periode prevue, l'animal retourne au refuge ou est confie a sa famille adoptante apres validation officielle.",
                fTexte);
        clauses.setLeading(14.5f);
        clauses.setSpacingAfter(20);
        doc.add(clauses);

        // Signatures
        PdfPTable signatures = new PdfPTable(2);
        signatures.setWidthPercentage(100);
        signatures.setSpacingBefore(6);
        signatures.addCell(blocSignature("Pour le refuge Refugia", "Nom, date et signature :", fLabel, fNote));
        signatures.addCell(blocSignature("La famille d'accueil (" + texte(f.getNom()) + ")", "Lu et approuve, date et signature :", fLabel, fNote));
        doc.add(signatures);

        Paragraph pied = new Paragraph("Document genere automatiquement par Refugia (MS3 Familles d'accueil).", fNote);
        pied.setAlignment(Element.ALIGN_CENTER);
        pied.setSpacingBefore(18);
        doc.add(pied);

        doc.close();
        return out.toByteArray();
    }

    private Paragraph sectionTitre(String titre, Font font) {
        Paragraph p = new Paragraph(titre, font);
        p.setSpacingBefore(6);
        p.setSpacingAfter(6);
        return p;
    }

    private PdfPTable tableauInfos() {
        PdfPTable t = new PdfPTable(new float[]{1.2f, 2.5f});
        t.setWidthPercentage(100);
        t.setSpacingAfter(12);
        return t;
    }

    private void ajouterLigne(PdfPTable table, String label, String valeur, Font fLabel, Font fTexte) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, fLabel));
        c1.setBackgroundColor(FOND_DOUX);
        c1.setBorderColor(BORDURE);
        c1.setPadding(7);
        PdfPCell c2 = new PdfPCell(new Phrase(valeur, fTexte));
        c2.setBorderColor(BORDURE);
        c2.setPadding(7);
        table.addCell(c1);
        table.addCell(c2);
    }

    private PdfPCell blocSignature(String titre, String sousTitre, Font fLabel, Font fNote) {
        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(BORDURE);
        cell.setPadding(10);
        cell.setMinimumHeight(78);
        cell.addElement(new Paragraph(titre, fLabel));
        Paragraph sub = new Paragraph(sousTitre, fNote);
        sub.setSpacingBefore(4);
        cell.addElement(sub);
        return cell;
    }

    private String champ(Map<String, Object> map, String cle, String defaut) {
        if (map == null) return defaut;
        Object v = map.get(cle);
        if (v == null) return defaut;
        String s = v.toString().trim();
        return s.isEmpty() ? defaut : s;
    }

    private String date(LocalDate d) {
        return d != null ? d.format(DATE_FR) : "Non definie";
    }

    private String texte(String s) {
        return (s != null && !s.isBlank()) ? s : "Non renseigne";
    }
}