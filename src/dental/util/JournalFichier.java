package dental.util;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * Étape 9 - Flux d'entrée/sortie (java.io) : équivalent Java de iostream (C++).
 *
 * Démonstration des deux directions :
 * - SORTIE : FileWriter -> PrintWriter (écriture dans un fichier texte, mode ajout)
 * - ENTREE : FileReader -> BufferedReader (lecture ligne par ligne)
 *
 * Le try-with-resources ferme automatiquement les flux, même en cas d'IOException
 * (exception vérifiée déjà étudiée à l'Étape 3).
 */
public final class JournalFichier {

    /** Fichier de journal créé dans le dossier du projet (gitignored). */
    private static final String CHEMIN = "dental-audit.log";

    private JournalFichier() {
        // Constructeur privé — classe utilitaire
    }

    /**
     * Écrit des lignes dans le journal (flux de SORTIE).
     * FileWriter(chemin, true) = mode ajout : l'historique n'est pas écrasé.
     */
    public static void ecrireLignes(List<String> lignes) throws IOException {
        try (FileWriter fichier = new FileWriter(CHEMIN, true);
             PrintWriter sortie = new PrintWriter(fichier)) {
            for (String ligne : lignes) {
                sortie.println(ligne);   // méthode println = équivalent de std::cout <<
            }
        } // fermeture automatique des deux flux ici
    }

    /**
     * Compte les lignes du journal (flux d'ENTREE).
     * BufferedReader = équivalent de std::getline en C++.
     *
     * @return nombre de lignes, 0 si le fichier n'existe pas encore
     */
    public static int compterLignes() throws IOException {
        File fichier = new File(CHEMIN);
        if (!fichier.exists()) {
            return 0;
        }
        try (BufferedReader entree = new BufferedReader(new FileReader(fichier))) {
            int nombre = 0;
            while (entree.readLine() != null) {
                nombre++;
            }
            return nombre;
        }
    }
}
