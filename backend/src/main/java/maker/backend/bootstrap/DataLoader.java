package maker.backend.bootstrap;

import maker.backend.entity.*;
import maker.backend.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Données initiales au démarrage.
 * Comptes : identifiants et mots de passe viennent de la configuration (backend/.env en local,
 * variables Render en production), jamais du code. Un compte sans mot de passe configuré n'est pas créé.
 * Données d'exemple (entrepôts, catégories, produits) : seulement si stockmaster.demo=true.
 */
@Configuration
public class DataLoader {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    /** Rôle → {clé de configuration, nom affiché} */
    private static final String[][] COMPTES = {
        {"ADMIN",        "admin",        "Administrateur"},
        {"GESTIONNAIRE", "gestionnaire", "Gestionnaire"},
        {"MAGASINIER",   "magasinier",   "Magasinier"},
        {"AUDITEUR",     "auditeur",     "Auditeur"},
    };

    /** Comptes créés par les anciennes versions : leurs mots de passe sont publics */
    private static final String[][] ANCIENS_COMPTES = {
        {"admin", "admin123"}, {"gestionnaire", "gest123"}, {"magasinier", "mag123"}, {"auditeur", "audit123"},
    };

    @Bean
    CommandLineRunner init(
            RoleRepository roleRepo,
            UtilisateurRepository userRepo,
            EntrepotRepository entrepotRepo,
            ZoneFrRepository zoneRepo,
            CategorieRepository categorieRepo,
            ProduitRepository produitRepo,
            PasswordEncoder passwordEncoder,
            @Value("${stockmaster.demo:false}") boolean demo,
            Environment config) {

        return args -> {

            // --- Rôles ---
            if (roleRepo.count() == 0) {
                for (String nom : new String[]{"ADMIN", "GESTIONNAIRE", "MAGASINIER", "AUDITEUR"}) {
                    Role r = new Role();
                    r.setNom(nom);
                    roleRepo.save(r);
                }
            }

            desactiverAnciensComptes(userRepo, passwordEncoder);
            creerComptes(userRepo, roleRepo, passwordEncoder, config);

            if (!demo) return;

            // --- Entrepôts de démonstration ---
            if (entrepotRepo.count() == 0) {
                Entrepot e1 = new Entrepot();
                e1.setNom("ENT-Paris");
                e1.setAdresse("12 Rue de la Logistique, Paris");
                e1.setResponsable("Jean Dupont");
                e1.setCapaciteTotale(10000);
                e1.setCapaciteUtilisee(3200);
                e1.setActif(true);
                entrepotRepo.save(e1);

                Entrepot e2 = new Entrepot();
                e2.setNom("ENT-Lyon");
                e2.setAdresse("5 Avenue du Stock, Lyon");
                e2.setResponsable("Marie Martin");
                e2.setCapaciteTotale(8000);
                e2.setCapaciteUtilisee(5500);
                e2.setActif(true);
                entrepotRepo.save(e2);

                // Zones rattachées à ENT-Paris
                String[] nomsZones  = {"Zone A - Réception", "Zone B - Stockage", "Zone C - Expédition"};
                int[]    capTotales = {3000, 5000, 2000};
                int[]    capUtil    = {800,  2400, 0};
                for (int i = 0; i < nomsZones.length; i++) {
                    ZoneFr z = new ZoneFr();
                    z.setNom(nomsZones[i]);
                    z.setEntrepot(e1);
                    z.setCapaciteTotale(capTotales[i]);
                    z.setCapaciteUtilisee(capUtil[i]);
                    z.setActif(true);
                    zoneRepo.save(z);
                }
            }

            // --- Catégories de démonstration ---
            if (categorieRepo.count() == 0) {
                for (String[] data : new String[][]{
                        {"Informatique",   "Matériel et accessoires informatiques"},
                        {"Électroménager", "Appareils électroménagers"},
                        {"Pièces auto",    "Pièces et accessoires automobiles"},
                        {"Alimentaire",    "Produits alimentaires"},
                }) {
                    Categorie c = new Categorie();
                    c.setNom(data[0]);
                    c.setDescription(data[1]);
                    c.setActif(true);
                    categorieRepo.save(c);
                }
            }

            // --- Produits de démonstration ---
            if (produitRepo.count() == 0) {
                Categorie catInfo    = categorieRepo.findAll().stream().filter(c -> c.getNom().equals("Informatique")).findFirst().orElse(null);
                Categorie catElec    = categorieRepo.findAll().stream().filter(c -> c.getNom().equals("Électroménager")).findFirst().orElse(null);
                Categorie catAuto    = categorieRepo.findAll().stream().filter(c -> c.getNom().equals("Pièces auto")).findFirst().orElse(null);

                Object[][] produits = {
                    {"PRD-001", "1234567890123", "Laptop Dell XPS",       catInfo,  800.0, 1200.0, 2.1,  0.003},
                    {"PRD-002", "9876543210987", "Clavier mécanique",     catInfo,   60.0,   95.0, 0.9,  0.001},
                    {"PRD-003", "1111222233334", "Réfrigérateur Samsung", catElec,  350.0,  550.0, 45.0, 0.5  },
                    {"PRD-004", "5555666677778", "Filtre à huile VW",     catAuto,    8.0,   18.0, 0.3,  0.0002},
                };
                for (Object[] d : produits) {
                    Produit p = new Produit();
                    p.setReference((String) d[0]);
                    p.setCodeBarre((String) d[1]);
                    p.setNom((String) d[2]);
                    p.setCategorie((Categorie) d[3]);
                    p.setPrixAchat((Double) d[4]);
                    p.setPrixVente((Double) d[5]);
                    p.setPoids((Double) d[6]);
                    p.setVolume((Double) d[7]);
                    p.setSupprime(false);
                    produitRepo.save(p);
                }
            }
        };
    }

    /** Aucun compte ne doit rester ouvert avec un mot de passe d'exemple publié dans l'historique du projet. */
    private static void desactiverAnciensComptes(UtilisateurRepository userRepo, PasswordEncoder encoder) {
        for (String[] c : ANCIENS_COMPTES) {
            userRepo.findByUsername(c[0])
                    .filter(u -> u.isActif() && encoder.matches(c[1], u.getMotDePasse()))
                    .ifPresent(u -> {
                        u.setActif(false);
                        userRepo.save(u);
                        log.warn("Compte '{}' désactivé : il utilisait encore le mot de passe d'exemple", c[0]);
                    });
        }
    }

    /**
     * Tant qu'aucun administrateur n'est actif, crée les comptes configurés (ou rétablit ceux du même nom).
     * Ensuite, ils se gèrent depuis la page Utilisateurs : un redémarrage ne les modifie plus.
     */
    private static void creerComptes(UtilisateurRepository userRepo, RoleRepository roleRepo,
                                     PasswordEncoder encoder, Environment config) {
        if (administrateurActif(userRepo)) return;

        String email = config.getProperty("stockmaster.comptes.email", "");
        for (String[] c : COMPTES) {
            String cle = "stockmaster.comptes." + c[1];
            String username = config.getProperty(cle + ".username", "");
            String motDePasse = config.getProperty(cle + ".password", "");
            if (username.isBlank() || motDePasse.isBlank()) continue;

            Utilisateur u = userRepo.findByUsername(username).orElseGet(Utilisateur::new);
            u.setUsername(username);
            u.setMotDePasse(encoder.encode(motDePasse));
            u.setActif(true);
            if (u.getNomComplet() == null) u.setNomComplet(c[2]);
            if (u.getEmail() == null && !email.isBlank()) u.setEmail(email);
            u.getRoles().clear();
            roleRepo.findByNom(c[0]).ifPresent(u.getRoles()::add);
            userRepo.save(u);
            log.info("Compte '{}' créé ({})", username, c[0]);
        }
        if (!administrateurActif(userRepo)) {
            log.error("Aucun compte administrateur : définir son mot de passe "
                    + "(SEED_ADMIN_PASSWORD dans backend/.env, ADMIN_PASSWORD en production) puis redémarrer");
        }
    }

    private static boolean administrateurActif(UtilisateurRepository userRepo) {
        return userRepo.findAll().stream()
                .anyMatch(u -> u.isActif() && u.getRoles().stream().anyMatch(role -> "ADMIN".equals(role.getNom())));
    }
}
