package com.awd.animaux.service;

import com.awd.animaux.common.exception.FichierInvalideException;
import com.awd.animaux.common.exception.RessourceIntrouvableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

/**
 * Photos envoyees depuis le PC : enregistrees sur disque (volume Docker /data/photos),
 * sous un nom aleatoire. La photo garde une url qui pointe vers MS1.
 */
@Component
public class StockagePhotos {

    private static final Logger LOG = LoggerFactory.getLogger(StockagePhotos.class);

    public static final String URL_PREFIXE = "/api/animaux/photos/fichiers/";
    public static final long TAILLE_MAX = 5L * 1024 * 1024;

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg", "image/png", "png", "image/webp", "webp");
    private static final Map<String, String> TYPES = Map.of(
            "jpg", "image/jpeg", "png", "image/png", "webp", "image/webp");
    private static final String NOM_VALIDE = "[0-9a-f\\-]{36}\\.(jpg|png|webp)";

    private final Path dossier;

    public StockagePhotos(@Value("${refugia.photos.dossier:photos}") String dossier) throws IOException {
        this.dossier = Path.of(dossier).toAbsolutePath().normalize();
        Files.createDirectories(this.dossier);
    }

    /** Verifie et enregistre le fichier ; renvoie son nom. */
    public String enregistrer(MultipartFile fichier) {
        if (fichier == null || fichier.isEmpty()) {
            throw new FichierInvalideException("Aucun fichier recu");
        }
        if (fichier.getSize() > TAILLE_MAX) {
            throw new FichierInvalideException("La photo depasse 5 Mo");
        }
        String extension = EXTENSIONS.get(fichier.getContentType());
        if (extension == null) {
            throw new FichierInvalideException("Format refuse : JPEG, PNG ou WebP uniquement");
        }
        try {
            byte[] contenu = fichier.getBytes();
            // On verifie le vrai contenu : un fichier renomme en .png n'est pas accepte.
            if (!signatureValide(contenu, extension)) {
                throw new FichierInvalideException("Le fichier n'est pas une image " + extension.toUpperCase());
            }
            String nom = UUID.randomUUID() + "." + extension;
            Files.write(dossier.resolve(nom), contenu);
            return nom;
        } catch (IOException e) {
            throw new UncheckedIOException("Enregistrement de la photo impossible", e);
        }
    }

    public Resource lire(String nom) {
        Path chemin = chemin(nom);
        if (!Files.isRegularFile(chemin)) {
            throw new RessourceIntrouvableException("Photo " + nom + " introuvable");
        }
        return new FileSystemResource(chemin);
    }

    public void supprimer(String nom) {
        try {
            Files.deleteIfExists(chemin(nom));
        } catch (IOException | RuntimeException e) {
            LOG.warn("Photo {} non supprimee : {}", nom, e.getMessage());
        }
    }

    public static String typeDe(String nom) {
        return TYPES.getOrDefault(nom.substring(nom.lastIndexOf('.') + 1), "application/octet-stream");
    }

    /** Nom du fichier si l'url pointe vers MS1, null pour une photo ajoutee par adresse web. */
    public static String nomDepuisUrl(String url) {
        return url != null && url.startsWith(URL_PREFIXE) ? url.substring(URL_PREFIXE.length()) : null;
    }

    /** Refuse tout nom qui n'a pas ete genere par MS1 (pas de "../" possible). */
    private Path chemin(String nom) {
        if (nom == null || !nom.matches(NOM_VALIDE)) {
            throw new RessourceIntrouvableException("Photo " + nom + " introuvable");
        }
        return dossier.resolve(nom);
    }

    private static boolean signatureValide(byte[] d, String extension) {
        return switch (extension) {
            case "jpg" -> d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF;
            case "png" -> d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G';
            case "webp" -> d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                    && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P';
            default -> false;
        };
    }
}