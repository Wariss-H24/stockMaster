package maker.backend.bootstrap;

import maker.backend.entity.*;
import maker.backend.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Données initiales au démarrage.
 * Mode démo (développement) : comptes et données d'exemple, si les tables sont vides.
 * Sinon (production) : rôles et un seul administrateur, dont le mot de passe vient de ADMIN_PASSWORD.
 */
@Configuration
public class DataLoader {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    /** Comptes d'exemple, publics : {identifiant, mot de passe, nom complet, rôle} */
    private static final String[][] COMPTES_DEMO = {
        {"admin",        "admin123",  "Administrateur", "ADMIN"},
        {"gestionnaire", "gest123",   "Pierre Martin",  "GESTIONNAIRE"},
        {"magasinier",   "mag123",    "Sophie Durand",  "MAGASINIER"},
        {"auditeur",     "audit123",  "Marc Leclerc",   "AUDITEUR"},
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
            @Value("${stockmaster.admin.password:}") String motDePasseAdmin) {

        return args -> {

            // --- Rôles ---
            if (roleRepo.count() == 0) {
                for (String nom : new String[]{"ADMIN", "GESTIONNAIRE", "MAGASINIER", "AUDITEUR"}) {
                    Role r = new Role();
                    r.setNom(nom);
                    roleRepo.save(r);
                }
            }

            if (!demo) {
                securiserComptes(userRepo, roleRepo, passwordEncoder, motDePasseAdmin);
                return;
            }

            // --- Utilisateurs de démonstration (mots de passe hashés BCrypt) ---
            if (userRepo.count() == 0) {
                for (String[] c : COMPTES_DEMO) {
                    creerCompte(userRepo, roleRepo, passwordEncoder, c[0], c[1], c[2], c[3]);
                }
            }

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

    /** Hors démo : aucun compte ne doit rester ouvert avec un mot de passe d'exemple. */
    private static void securiserComptes(UtilisateurRepository userRepo, RoleRepository roleRepo,
                                         PasswordEncoder encoder, String motDePasseAdmin) {
        boolean motDePasseFourni = !motDePasseAdmin.isBlank();

        if (userRepo.count() == 0) {
            if (motDePasseFourni) {
                creerCompte(userRepo, roleRepo, encoder, "admin", motDePasseAdmin, "Administrateur", "ADMIN");
                log.info("Compte 'admin' créé avec le mot de passe de ADMIN_PASSWORD");
            } else {
                log.error("Aucun compte administrateur : définir ADMIN_PASSWORD puis redémarrer");
            }
            return;
        }

        // Base déjà remplie par une ancienne version : neutraliser les comptes d'exemple restés tels quels
        for (String[] c : COMPTES_DEMO) {
            userRepo.findByUsername(c[0])
                    .filter(u -> encoder.matches(c[1], u.getMotDePasse()))
                    .ifPresent(u -> {
                        if (c[0].equals("admin") && motDePasseFourni) {
                            u.setMotDePasse(encoder.encode(motDePasseAdmin));
                            u.setActif(true);
                            log.warn("Mot de passe d'exemple de 'admin' remplacé par celui de ADMIN_PASSWORD");
                        } else {
                            u.setActif(false);
                            log.warn("Compte '{}' désactivé : il utilisait encore le mot de passe d'exemple", c[0]);
                        }
                        userRepo.save(u);
                    });
        }
    }

    private static void creerCompte(UtilisateurRepository userRepo, RoleRepository roleRepo, PasswordEncoder encoder,
                                    String username, String motDePasse, String nomComplet, String role) {
        Utilisateur u = new Utilisateur();
        u.setUsername(username);
        u.setMotDePasse(encoder.encode(motDePasse));
        u.setNomComplet(nomComplet);
        u.setActif(true);
        roleRepo.findByNom(role).ifPresent(r -> u.getRoles().add(r));
        userRepo.save(u);
    }
}
