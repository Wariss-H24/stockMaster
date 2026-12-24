package maker.backend;

import maker.backend.entity.Utilisateur;
import maker.backend.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

/** Hors mode démo : un seul administrateur, et plus aucun mot de passe d'exemple utilisable. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:prod-tests;DB_CLOSE_DELAY=-1",
        "stockmaster.demo=false", "stockmaster.admin.password=mot-de-passe-choisi"})
class ComptesProductionTests {

    @Autowired CommandLineRunner init;
    @Autowired UtilisateurRepository utilisateurs;
    @Autowired ProduitRepository produits;
    @Autowired PasswordEncoder encoder;

    @Test
    void demarrageSansCompteDemo_puisNeutralisationDesAnciens() throws Exception {
        assertThat(utilisateurs.findAll()).extracting(Utilisateur::getUsername).containsExactly("admin");
        assertThat(encoder.matches("mot-de-passe-choisi", admin().getMotDePasse())).isTrue();
        assertThat(produits.count()).isZero();

        // Base laissée par une ancienne version
        Utilisateur a = admin();
        a.setMotDePasse(encoder.encode("admin123"));
        utilisateurs.save(a);
        enregistrer("magasinier", "mag123");
        enregistrer("gestionnaire", "mot-de-passe-change");

        init.run();

        assertThat(encoder.matches("mot-de-passe-choisi", admin().getMotDePasse())).isTrue();
        assertThat(utilisateurs.findByUsername("magasinier").orElseThrow().isActif()).isFalse();
        assertThat(utilisateurs.findByUsername("gestionnaire").orElseThrow().isActif()).isTrue();
    }

    private Utilisateur admin() { return utilisateurs.findByUsername("admin").orElseThrow(); }

    private void enregistrer(String username, String motDePasse) {
        Utilisateur u = new Utilisateur();
        u.setUsername(username);
        u.setNomComplet(username);
        u.setMotDePasse(encoder.encode(motDePasse));
        utilisateurs.save(u);
    }
}
