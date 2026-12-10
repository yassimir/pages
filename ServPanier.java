package com.gharnata.service;

import com.gharnata.entity.Panier;
import com.gharnata.entity.PanierItems;
import com.gharnata.entity.Produit;
import com.gharnata.entity.Utilisateur;
import com.gharnata.enums.TypeStock;
import com.gharnata.repository.RePanItem;
import com.gharnata.repository.RepPanier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
public class ServPanier {

    private final RepPanier repPanier;
    private final RePanItem rePanItem;
    private final UtilisateurConnecteService utilisateurConnecteService;

    public ServPanier(RepPanier repPanier, RePanItem rePanItem, UtilisateurConnecteService utilisateurConnecteService) {
        this.repPanier = repPanier;
        this.rePanItem = rePanItem;
        this.utilisateurConnecteService = utilisateurConnecteService;
    }

    public Panier checkPanierExi(){
        return getPanierUtilisateurConnecte();
    }
    /*public PanierItems addPItem(Produit produit, Panier panier, int quant){
        PanierItems panierItem = new PanierItems();
        panierItem.setPanier(panier);
        panierItem.setProduit(produit);
        panierItem.setQuantite(quant);
        panierItem.setMontant(
                produit.getPrixVente().multiply(BigDecimal.valueOf(quant))
        );
        return this.rePanItem.save(panierItem);
    }*/
    public PanierItems addPItem(Produit produit, Panier panier, int quant) {
        return addPItem(
                produit,
                panier,
                quant,
                TypeStock.NORMAL,
                produit.getPrixVente()
        );
    }


    public PanierItems addPItem(
            Produit produit,
            Panier panier,
            int quant,
            TypeStock typeStock,
            BigDecimal prixUnitaire) {

        if (quant <= 0) {
            throw new IllegalArgumentException(
                    "La quantité doit être supérieure à zéro."
            );
        }

        if (produit == null || panier == null || typeStock == null) {
            throw new IllegalArgumentException(
                    "Le produit, le panier ou le type de stock est invalide."
            );
        }

        // Déterminer le prix réellement appliqué.
        BigDecimal prixApplique;

        if (typeStock == TypeStock.NORMAL) {

            prixApplique = produit.getPrixVente();

            if (prixApplique == null || prixApplique.signum() < 0) {
                throw new IllegalArgumentException(
                        "Le prix normal du produit est invalide."
                );
            }

        } else {

            if (prixUnitaire == null || prixUnitaire.signum() < 0) {
                throw new IllegalArgumentException(
                        "Le prix négocié est invalide."
                );
            }

            prixApplique = prixUnitaire;
        }

        List<PanierItems> lignes = rePanItem.findAllByPanier(panier);

        for (PanierItems ligne : lignes) {

            boolean memeProduit = Objects.equals(
                    ligne.getProduit().getId(),
                    produit.getId()
            );

            boolean memeType = ligne.getTypeStock() == typeStock;

            BigDecimal ancienPrix = ligne.getPrixUnitaire();

            boolean memePrix = ancienPrix != null
                    && ancienPrix.compareTo(prixApplique) == 0;

            if (memeProduit && memeType && memePrix) {

                ligne.setQuantite(ligne.getQuantite() + quant);

                ligne.setMontant(
                        prixApplique.multiply(
                                BigDecimal.valueOf(ligne.getQuantite())
                        )
                );

                return rePanItem.save(ligne);
            }
        }

        PanierItems panierItem = new PanierItems();

        panierItem.setPanier(panier);
        panierItem.setProduit(produit);
        panierItem.setQuantite(quant);
        panierItem.setTypeStock(typeStock);
        panierItem.setPrixUnitaire(prixApplique);

        panierItem.setMontant(
                prixApplique.multiply(BigDecimal.valueOf(quant))
        );

        return rePanItem.save(panierItem);
    }

    public boolean checkItemExist(Panier panier, Produit produit){
        List<PanierItems> lsPI = this.rePanItem.findAllByPanier(panier);
        if (lsPI.isEmpty()){
            return false;
        }
        for (PanierItems panierItem : lsPI){
            if(Objects.equals(panierItem.getProduit().getRef(), produit.getRef())){
                return true;
            }
        }
        return false;
    }

    public boolean checkItemExist(
            Panier panier,
            Produit produit,
            TypeStock typeStock,
            BigDecimal prixUnitaire) {

        List<PanierItems> lignes = rePanItem.findAllByPanier(panier);

        return lignes.stream().anyMatch(ligne ->
                Objects.equals(ligne.getProduit().getId(), produit.getId())
                        && ligne.getTypeStock() == typeStock
                        && ligne.getPrixUnitaire() != null
                        && ligne.getPrixUnitaire().compareTo(prixUnitaire) == 0
        );
    }

    public List<PanierItems> getPanierItemsByAdm() {
        Panier panier = getPanierUtilisateurConnecte();
        return this.rePanItem.findAllByPanier(panier);

    }
    public void deleteItemById(int id){
        this.rePanItem.deleteById(id);
    }

    public void clearCart() {
        Panier panier = getPanierUtilisateurConnecte();
        List<PanierItems> lPI = this.rePanItem.findAllByPanier(panier);
        this.rePanItem.deleteAll(lPI);
    }

    /*public BigDecimal calculPanierMss(List<PanierItems> lPI) {
        BigDecimal mht = BigDecimal.ZERO;
        for (PanierItems panierItem : lPI) {
            mht = mht.add(
                    panierItem.getProduit()
                            .getPrixVente()
                            .multiply(BigDecimal.valueOf(panierItem.getQuantite()))
            );
        }
        return mht;
    }*/

    public BigDecimal calculPanierMss(List<PanierItems> lPI) {

        BigDecimal mht = BigDecimal.ZERO;

        for (PanierItems panierItem : lPI) {

            BigDecimal prix = panierItem.getPrixUnitaire();

            // Compatibilité avec les anciennes lignes du panier
            if (prix == null) {

                if (panierItem.getTypeStock() == TypeStock.CASSE) {
                    throw new IllegalStateException(
                            "Le prix négocié du produit cassé est manquant."
                    );
                }

                prix = panierItem.getProduit().getPrixVente();
            }

            BigDecimal montantLigne = prix.multiply(
                    BigDecimal.valueOf(panierItem.getQuantite())
            );

            mht = mht.add(montantLigne);
        }

        return mht;
    }

    public void checkProductExi(Produit produit) {
        List<PanierItems> lPI = this.rePanItem.findByProduit(produit);
        if (!lPI.isEmpty()){
            this.rePanItem.deleteAll(lPI);
        }
    }

    public void checkProductsExi(List<Produit> prods) {
        List<PanierItems> lPI = this.rePanItem.findByProduitIn(prods);
        if (!lPI.isEmpty()){
            this.rePanItem.deleteAll(lPI);
        }
    }

    public Panier getPanierUtilisateurConnecte() {

        Utilisateur utilisateur =
                utilisateurConnecteService.getUtilisateurConnecte();

        return repPanier.findByUtilisateur_Id(utilisateur.getId())
                .orElseGet(() -> {
                    Panier panier = new Panier();
                    panier.setUtilisateur(utilisateur);
                    return repPanier.save(panier);
                });
    }
}
