package maker.backend.mapper;

import maker.backend.dto.ProduitDTO;
import maker.backend.entity.Categorie;
import maker.backend.entity.Produit;
import org.springframework.stereotype.Component;

@Component
public class ProduitMapper {

    public ProduitDTO toDTO(Produit p) {
        ProduitDTO dto = new ProduitDTO();
        dto.setId(p.getId());
        dto.setReference(p.getReference());
        dto.setCodeBarre(p.getCodeBarre());
        dto.setNom(p.getNom());
        if (p.getCategorie() != null) {
            dto.setCategorieId(p.getCategorie().getId());
            dto.setCategorieNom(p.getCategorie().getNom());
        }
        dto.setDescription(p.getDescription());
        dto.setPrixAchat(p.getPrixAchat());
        dto.setPrixVente(p.getPrixVente());
        dto.setPoids(p.getPoids());
        dto.setVolume(p.getVolume());
        dto.setStockMinDefaut(p.getStockMinDefaut());
        dto.setSupprime(p.isSupprime());
        return dto;
    }

    /** Vide → null : la contrainte d'unicité n'accepterait qu'un seul code-barres "". */
    public static String normaliserCodeBarre(String codeBarre) {
        return codeBarre == null || codeBarre.isBlank() ? null : codeBarre.trim();
    }

    public Produit toEntity(ProduitDTO dto) {
        Produit p = new Produit();
        p.setReference(dto.getReference());
        p.setCodeBarre(normaliserCodeBarre(dto.getCodeBarre()));
        p.setNom(dto.getNom());
        p.setDescription(dto.getDescription());
        p.setPrixAchat(dto.getPrixAchat());
        p.setPrixVente(dto.getPrixVente());
        p.setPoids(dto.getPoids());
        p.setVolume(dto.getVolume());
        p.setStockMinDefaut(dto.getStockMinDefaut() != null ? dto.getStockMinDefaut() : 0);
        p.setSupprime(false);
        return p;
    }
}
