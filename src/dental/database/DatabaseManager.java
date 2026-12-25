package dental.database;

import dental.util.SecurityUtils;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Gestionnaire de base de données relationnelle MySQL.
 * Implémente :
 * - Le chargement du pilote JDBC MySQL (Connector/J)
 * - La création automatique de la base, des tables si elles n'existent pas
 * - L'initialisation des utilisateurs et patients de test (Seed)
 * - L'utilisation systématique de requêtes préparées (sécurité contre injection SQL)
 *
 * Configuration, par ordre de priorité :
 *   1. Variables d'environnement : DB_URL, DB_USER, DB_PASSWORD
 *   2. Propriétés système : db.url, db.user, db.password
 *   3. Fichier db.properties à la racine du projet (voir db.properties.example)
 *   4. Valeurs locales par défaut : 127.0.0.1:3306, base dental_school,
 *      utilisateur root, sans mot de passe (XAMPP / docker-compose.yml)
 */
public final class DatabaseManager {

    private static final String DEFAULT_URL =
            "jdbc:mysql://127.0.0.1:3306/dental_school"
            + "?useSSL=false"
            + "&allowPublicKeyRetrieval=true"
            + "&serverTimezone=UTC"
            + "&characterEncoding=UTF-8"
            + "&createDatabaseIfNotExist=true";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private static Properties configFichier;

    static {
        // Enregistrement explicite du pilote JDBC MySQL
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("ERREUR : Pilote com.mysql.cj.jdbc.Driver introuvable dans le classpath !");
            System.err.println("Vérifiez que lib/mysql-connector-j.jar est présent (compile.bat le télécharge).");
            e.printStackTrace();
        }
    }

    private DatabaseManager() {
    }

    private static Properties chargerConfigFichier() {
        if (configFichier != null) {
            return configFichier;
        }
        configFichier = new Properties();
        try (InputStream in = new FileInputStream("db.properties")) {
            configFichier.load(in);
        } catch (IOException e) {
            // Pas de db.properties : les valeurs locales par défaut sont utilisées.
        }
        return configFichier;
    }

    private static String config(String variableEnv, String propriete, String valeurDefaut) {
        String valeur = System.getenv(variableEnv);
        if (valeur != null && !valeur.isEmpty()) {
            return valeur;
        }
        valeur = System.getProperty(propriete);
        if (valeur != null && !valeur.isEmpty()) {
            return valeur;
        }
        valeur = chargerConfigFichier().getProperty(propriete);
        if (valeur != null) {
            return valeur;
        }
        return valeurDefaut;
    }

    /**
     * Ouvre et retourne une nouvelle connexion vers la base de données MySQL.
     * La base est créée automatiquement si elle n'existe pas encore
     * (createDatabaseIfNotExist=true dans l'URL par défaut).
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                config("DB_URL", "db.url", DEFAULT_URL),
                config("DB_USER", "db.user", DEFAULT_USER),
                config("DB_PASSWORD", "db.password", DEFAULT_PASSWORD));
    }

    /**
     * Initialise la structure de la base de données (Tables et données initiales).
     */
    public static void initialiserBaseDeDonnees() {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {

            // Table des utilisateurs (héritage stocké en table unique avec colonne 'role')
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS users ("
                    + "id INT PRIMARY KEY AUTO_INCREMENT, "
                    + "cin VARCHAR(20) NOT NULL UNIQUE, "
                    + "nom VARCHAR(100) NOT NULL, "
                    + "prenom VARCHAR(100) NOT NULL, "
                    + "email VARCHAR(150), "
                    + "telephone VARCHAR(30), "
                    + "login VARCHAR(50) NOT NULL UNIQUE, "
                    + "mot_de_passe VARCHAR(255) NOT NULL, "
                    + "role VARCHAR(20) NOT NULL, "
                    + "specialite VARCHAR(150), "
                    + "numero_ordre VARCHAR(50), "
                    + "date_embauche DATE"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

            // Table des patients
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS patients ("
                    + "id INT PRIMARY KEY AUTO_INCREMENT, "
                    + "cin VARCHAR(20) NOT NULL UNIQUE, "
                    + "nom VARCHAR(100) NOT NULL, "
                    + "prenom VARCHAR(100) NOT NULL, "
                    + "sexe VARCHAR(10) NOT NULL, "
                    + "age INT NOT NULL, "
                    + "telephone VARCHAR(30), "
                    + "email VARCHAR(150), "
                    + "adresse VARCHAR(255), "
                    + "mutuelle VARCHAR(100), "
                    + "antecedents TEXT"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;");

            // Données initiales pour les utilisateurs si la table est vide
            seederUtilisateurs(conn);

            // Données initiales pour les patients si la table est vide
            seederPatients(conn);

        } catch (SQLException e) {
            System.err.println("Erreur lors de l'initialisation de la base MySQL : " + e.getMessage());
            System.err.println("Vérifiez que MySQL est démarré (XAMPP ou docker compose up -d) "
                    + "et que db.properties / DB_URL / DB_USER / DB_PASSWORD sont corrects.");
            e.printStackTrace();
        }
    }

    private static void seederUtilisateurs(Connection conn) throws SQLException {
        try (Statement checkStmt = conn.createStatement();
             ResultSet rs = checkStmt.executeQuery("SELECT COUNT(*) AS total FROM users")) {
            if (rs.next() && rs.getInt("total") == 0) {
                String sql = "INSERT INTO users (cin, nom, prenom, email, telephone, login, mot_de_passe, role, specialite, numero_ordre, date_embauche) "
                           + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    // 1. Compte Dentiste (mot de passe initial : 'admin123', hashé SHA-256)
                    ps.setString(1, "AB123456");
                    ps.setString(2, "El Amrani");
                    ps.setString(3, "Karim");
                    ps.setString(4, "karim.amrani@cabinet.ma");
                    ps.setString(5, "0611223344");
                    ps.setString(6, "dentiste");
                    ps.setString(7, SecurityUtils.hacherMotDePasse("admin123"));
                    ps.setString(8, "DENTISTE");
                    ps.setString(9, "Chirurgie Dentaire & Implantologie");
                    ps.setString(10, "ORD-98745");
                    ps.setString(11, null);
                    ps.executeUpdate();

                    // 2. Compte Assistant (mot de passe initial : 'pass123', hashé SHA-256)
                    ps.setString(1, "CD789012");
                    ps.setString(2, "Bennani");
                    ps.setString(3, "Salma");
                    ps.setString(4, "salma.bennani@cabinet.ma");
                    ps.setString(5, "0655667788");
                    ps.setString(6, "assistant");
                    ps.setString(7, SecurityUtils.hacherMotDePasse("pass123"));
                    ps.setString(8, "ASSISTANT");
                    ps.setString(9, null);
                    ps.setString(10, null);
                    ps.setString(11, "2022-09-01");
                    ps.executeUpdate();
                }
            }
        }
    }

    private static void seederPatients(Connection conn) throws SQLException {
        try (Statement checkStmt = conn.createStatement();
             ResultSet rs = checkStmt.executeQuery("SELECT COUNT(*) AS total FROM patients")) {
            if (rs.next() && rs.getInt("total") == 0) {
                String sql = "INSERT INTO patients (cin, nom, prenom, sexe, age, telephone, email, adresse, mutuelle, antecedents) "
                           + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    Object[][] patients = {
                        {"BK654321", "Alami", "Yassine", "M", 34, "0612345678", "yassine.alami@email.com", "Rabat Agdal", "CNSS", "Aucun"},
                        {"BJ987654", "Chraibi", "Houda", "F", 28, "0678901234", "houda.chraibi@email.com", "Casablanca Maarif", "CNOPS", "Allergie Pénicilline"},
                        {"BE112233", "Tazi", "Omar", "M", 62, "0661122334", "omar.tazi@email.com", "Fès Centre", "AXA", "Diabète type 2, Hypertension"},
                        {"BL445566", "Idrissi", "Khadija", "F", 45, "0622334455", "khadija.idrissi@email.com", "Marrakech Guéliz", "CNSS", "Aucun"}
                    };

                    for (Object[] p : patients) {
                        ps.setString(1, (String) p[0]);
                        ps.setString(2, (String) p[1]);
                        ps.setString(3, (String) p[2]);
                        ps.setString(4, (String) p[3]);
                        ps.setInt(5, (Integer) p[4]);
                        ps.setString(6, (String) p[5]);
                        ps.setString(7, (String) p[6]);
                        ps.setString(8, (String) p[7]);
                        ps.setString(9, (String) p[8]);
                        ps.setString(10, (String) p[9]);
                        ps.executeUpdate();
                    }
                }
            }
        }
    }
}
