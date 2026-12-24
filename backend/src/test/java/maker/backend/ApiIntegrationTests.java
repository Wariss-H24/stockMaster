package maker.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import maker.backend.entity.Fournisseur;
import maker.backend.repository.*;
import maker.backend.service.StockService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Tests de bout en bout : vrai serveur HTTP, vraie chaîne de sécurité, base H2 dédiée. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:api-tests;DB_CLOSE_DELAY=-1")
class ApiIntegrationTests {

    @Autowired TestRestTemplate http;
    @Autowired ObjectMapper json;
    @Autowired EntrepotRepository entrepots;
    @Autowired ZoneFrRepository zones;
    @Autowired FournisseurRepository fournisseurs;
    @Autowired StockService stocks;
    @Autowired UtilisateurRepository utilisateurs;

    @Test
    void sansTokenOuAvecTokenInvalide_401() throws Exception {
        assertThat(appel(HttpMethod.GET, "/api/produits", null, null).getStatusCode().value()).isEqualTo(401);
        assertThat(appel(HttpMethod.GET, "/api/produits", "invalide", null).getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void roleInsuffisant_403_etNon401() throws Exception {
        // Un 401 ici déconnecterait l'utilisateur côté frontend
        assertThat(appel(HttpMethod.GET, "/api/utilisateurs", token("magasinier", "mag-test"), null)
                .getStatusCode().value()).isEqualTo(403);
    }

    @Test
    void compteDesactivePuisSupprime_leTokenNeFonctionnePlus() throws Exception {
        String nom = "temp-" + UUID.randomUUID();
        lire(appel(HttpMethod.POST, "/api/utilisateurs", admin(), Map.of("username", nom,
                "motDePasse", "secret", "nomComplet", "Temp", "roles", List.of("MAGASINIER"))));
        String token = token(nom, "secret");
        assertThat(appel(HttpMethod.GET, "/api/produits", token, null).getStatusCode().value()).isEqualTo(200);

        String url = "/api/utilisateurs/" + utilisateurs.findByUsername(nom).orElseThrow().getId();
        appel(HttpMethod.DELETE, url + "/desactiver", admin(), null);
        assertThat(appel(HttpMethod.GET, "/api/produits", token, null).getStatusCode().value()).isEqualTo(401);

        appel(HttpMethod.DELETE, url, admin(), null);
        assertThat(appel(HttpMethod.GET, "/api/produits", token, null).getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void inscriptionPubliqueDesactivee_aucunCompteCree() {
        String nom = "intrus-" + UUID.randomUUID();
        assertThat(appel(HttpMethod.POST, "/api/auth/register", null,
                Map.of("username", nom, "motDePasse", "secret", "nomComplet", "Intrus"))
                .getStatusCode().value()).isEqualTo(404);
        assertThat(utilisateurs.findByUsername(nom)).isEmpty();
    }

    @Test
    void produits_sansCodeBarreAutorises_maisReferenceEnDouble409() throws Exception {
        String ref = nouvelleReference();
        creerProduit(ref);
        creerProduit(nouvelleReference());
        assertThat(appel(HttpMethod.POST, "/api/produits", admin(),
                Map.of("reference", ref, "nom", "Doublon")).getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void reception_puisSortie_metAJourLeStock() throws Exception {
        long produit = creerProduit(nouvelleReference());
        long paris = entrepot("ENT-Paris");
        receptionner(produit, paris, 10);
        assertThat(stock(produit).get("quantiteDisponible").asInt()).isEqualTo(10);

        long bon = lire(appel(HttpMethod.POST, "/api/bon-sorties", admin(), sortie(produit, paris, 4))).get("id").asLong();
        assertThat(appel(HttpMethod.POST, "/api/bon-sorties/" + bon + "/valider", admin(), null)
                .getStatusCode().value()).isEqualTo(200);
        assertThat(stock(produit).get("quantiteDisponible").asInt()).isEqualTo(6);
    }

    @Test
    void seuils_enregistres_etMaximumInferieurAuMinimumRefuse() throws Exception {
        long produit = creerProduit(nouvelleReference());
        receptionner(produit, entrepot("ENT-Paris"), 10);
        long id = stock(produit).get("id").asLong();

        stocks.majSeuils(id, 5, 50);
        assertThat(stock(produit).get("stockMin").asInt()).isEqualTo(5);
        assertThat(stock(produit).get("stockMax").asInt()).isEqualTo(50);
        assertThatThrownBy(() -> stocks.majSeuils(id, 5, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThat(stock(produit).get("stockMax").asInt()).isEqualTo(50);
    }

    @Test
    void tableauDeBord_accessibleAuMagasinier() throws Exception {
        assertThat(appel(HttpMethod.GET, "/api/dashboard/kpis", token("magasinier", "mag-test"), null)
                .getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void sortieSuperieureAuStock_refuseeSansModifierLeStock() throws Exception {
        long produit = creerProduit(nouvelleReference());
        long paris = entrepot("ENT-Paris");
        receptionner(produit, paris, 3);
        long bon = lire(appel(HttpMethod.POST, "/api/bon-sorties", admin(), sortie(produit, paris, 4))).get("id").asLong();
        assertThat(appel(HttpMethod.POST, "/api/bon-sorties/" + bon + "/valider", admin(), null)
                .getStatusCode().value()).isEqualTo(400);
        assertThat(stock(produit).get("quantiteDisponible").asInt()).isEqualTo(3);
    }

    @Test
    void modifierUnBonDeSortie_changeAussiLEntrepot() throws Exception {
        long produit = creerProduit(nouvelleReference());
        long lyon = entrepot("ENT-Lyon");
        long bon = lire(appel(HttpMethod.POST, "/api/bon-sorties", admin(),
                sortie(produit, entrepot("ENT-Paris"), 1))).get("id").asLong();
        JsonNode modifie = lire(appel(HttpMethod.PUT, "/api/bon-sorties/" + bon, admin(), sortie(produit, lyon, 1)));
        assertThat(modifie.get("entrepotId").asLong()).isEqualTo(lyon);
    }

    @Test
    void reception_zoneDUnAutreEntrepot_400() throws Exception {
        long produit = creerProduit(nouvelleReference());
        long zoneParis = zones.findAll().get(0).getId();
        assertThat(appel(HttpMethod.POST, "/api/bon-receptions", admin(), Map.of(
                "fournisseurId", fournisseur(), "entrepotId", entrepot("ENT-Lyon"), "zoneId", zoneParis,
                "lignes", List.of(Map.of("produitId", produit, "quantite", 1)))).getStatusCode().value()).isEqualTo(400);
    }

    // --- Utilitaires ---

    private ResponseEntity<String> appel(HttpMethod methode, String url, String token, Object corps) {
        HttpHeaders entetes = new HttpHeaders();
        entetes.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) entetes.setBearerAuth(token);
        return http.exchange(url, methode, new HttpEntity<>(corps, entetes), String.class);
    }

    private JsonNode lire(ResponseEntity<String> reponse) throws Exception {
        assertThat(reponse.getStatusCode().is2xxSuccessful()).as(reponse.toString()).isTrue();
        return json.readTree(reponse.getBody());
    }

    private String token(String username, String motDePasse) throws Exception {
        return lire(appel(HttpMethod.POST, "/api/auth/login", null,
                Map.of("username", username, "motDePasse", motDePasse))).get("token").asText();
    }

    private String admin() throws Exception { return token("admin", "admin-test"); }

    private String nouvelleReference() { return "T-" + UUID.randomUUID(); }

    private long creerProduit(String reference) throws Exception {
        return lire(appel(HttpMethod.POST, "/api/produits", admin(),
                Map.of("reference", reference, "nom", "Produit test", "codeBarre", "", "prixAchat", 10))).get("id").asLong();
    }

    private long entrepot(String nom) {
        return entrepots.findAll().stream().filter(e -> e.getNom().equals(nom)).findFirst().orElseThrow().getId();
    }

    private long fournisseur() {
        Fournisseur f = new Fournisseur();
        f.setNom("Fournisseur test");
        return fournisseurs.save(f).getId();
    }

    private void receptionner(long produit, long entrepot, int quantite) throws Exception {
        long bon = lire(appel(HttpMethod.POST, "/api/bon-receptions", admin(), Map.of(
                "fournisseurId", fournisseur(), "entrepotId", entrepot, "controleQualiteOk", true,
                "lignes", List.of(Map.of("produitId", produit, "quantite", quantite))))).get("id").asLong();
        lire(appel(HttpMethod.POST, "/api/bon-receptions/" + bon + "/valider", admin(), null));
    }

    private Map<String, Object> sortie(long produit, long entrepot, int quantite) {
        return Map.of("entrepotId", entrepot, "destination", "Client",
                "lignes", List.of(Map.of("produitId", produit, "quantite", quantite)));
    }

    private JsonNode stock(long produit) throws Exception {
        for (JsonNode s : lire(appel(HttpMethod.GET, "/api/stocks", admin(), null))) {
            if (s.get("produitId").asLong() == produit) return s;
        }
        throw new AssertionError("Aucun stock pour le produit " + produit);
    }
}
