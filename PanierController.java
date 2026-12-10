package com.gharnata.controller;

import com.gharnata.entity.Commande;
import com.gharnata.entity.Panier;
import com.gharnata.entity.PanierItems;
import com.gharnata.entity.Produit;
import com.gharnata.service.ServCommande;
import com.gharnata.service.ServNotification;
import com.gharnata.service.ServPanier;
import com.gharnata.service.ServProduit;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import com.gharnata.enums.TypeStock;
import java.math.BigDecimal;

@Controller
@RequestMapping("/panier")
public class PanierController {

    private final ServPanier servPanier;
    private final ServProduit servProduit;
    private final ServNotification servNotification;
    private final ServCommande servCommande;

    public PanierController(ServPanier servPanier, ServProduit servProduit, ServNotification servNotification,
                            ServCommande servCommande) {
        this.servPanier = servPanier;
        this.servProduit = servProduit;
        this.servNotification = servNotification;
        this.servCommande = servCommande;
    }

    @GetMapping
    public String showPanier(Model model){
        List<PanierItems> panierItems = this.servPanier.getPanierItemsByAdm();
        model.addAttribute("items", panierItems );
        model.addAttribute("notif",servNotification.nbNotif());
        model.addAttribute("cats", this.servProduit.getAllCats());
        return "gest/panier";
    }
    @PostMapping("/addToPanier")
    public String addToPanier(@RequestParam("id") Long id, @RequestParam("quant") int quant, RedirectAttributes attributes){
        if(quant<=0){
            attributes.addFlashAttribute("error", "Veuillez choisir une quantité.");
            return"redirect:/products/"+id+"/details";
        }
        Panier panier = servPanier.checkPanierExi();
        Produit produit = this.servProduit.getProductById(id);
        if (this.servPanier.checkItemExist(panier,produit)){
            attributes.addFlashAttribute("error", "Ce produit existe déjà dans le panier.");
            return"redirect:/products/"+id+"/details";
        }
        PanierItems panierItem = this.servPanier.addPItem(produit, panier, quant);
        if (panierItem==null){
            attributes.addFlashAttribute("error", "Problème lors de l'ajout au panier.");
        }else{
            attributes.addFlashAttribute("success", quant + " "+produit.getName() +" ajouté(s) au panier");
        }
        return"redirect:/products/"+id+"/details";
    }
    /*@PostMapping("/addToPanier-m")
    public String addToPanierM(@RequestParam("productId") Long productId, @RequestParam("quant") int quant, RedirectAttributes attributes){
        if(quant<=0){
            attributes.addFlashAttribute("error", "Veuillez choisir une quantité.");
            return"redirect:/commands/new";
        }
        Produit produit = this.servProduit.getProductById(productId);
        if(produit==null){
            attributes.addFlashAttribute("error", "Vérifiez la référence : ");
            return"redirect:/commands/new";
        }
        Panier panier = servPanier.checkPanierExi();
        if (this.servPanier.checkItemExist(panier,produit)){
            attributes.addFlashAttribute("error", "Ce produit existe déjà dans le panier.");
            return"redirect:/commands/new";
        }

        int qteDispo = this.servCommande.checkProductInStock(produit);
        if (qteDispo==0){
            attributes.addFlashAttribute("error", "Le produit " + produit.getRef() + " est actuellement en rupture de stock.");
            attributes.addFlashAttribute("qteEnHold",0);
            return"redirect:/commands/new";
        }
        if (quant>qteDispo){
            int qteEnHold = produit.getQuantite()-qteDispo;
            List<Commande> lcP = this.servCommande.findCommandProduitEx(produit);
            attributes.addFlashAttribute("error", "Il existe juste "+qteDispo+" Pièce(s) de cette référence : "+produit.getRef()+ " en stock.");
            attributes.addFlashAttribute("qteEnHold",qteEnHold);
            attributes.addFlashAttribute("lcP", lcP);
            return"redirect:/commands/new";
        }
        PanierItems panierItem = this.servPanier.addPItem(produit, panier, quant);
        if (panierItem==null) {
            attributes.addFlashAttribute("error", "Problème lors de l'ajout au panier.");
        }
        return"redirect:/commands/new";
    }*/
    @PostMapping("/addToPanier-m")
    public String addToPanierM(
            @RequestParam("productId") Long productId,
            @RequestParam("quant") int quant,
            @RequestParam(defaultValue = "NORMAL") TypeStock typeStock,
            @RequestParam(required = false) BigDecimal prixUnitaire,
            RedirectAttributes attributes) {

        if (quant <= 0) {
            attributes.addFlashAttribute("error", "Veuillez choisir une quantité.");
            return "redirect:/commands/new";
        }

        Produit produit = this.servProduit.getProductById(productId);

        if (produit == null) {
            attributes.addFlashAttribute("error", "Produit introuvable.");
            return "redirect:/commands/new";
        }

        if (typeStock == null) {
            typeStock = TypeStock.NORMAL;
        }

        // Le prix négocié est obligatoire pour le stock cassé.
        if (typeStock == TypeStock.CASSE
                && (prixUnitaire == null || prixUnitaire.signum() < 0)) {
            attributes.addFlashAttribute(
                    "error",
                    "Veuillez saisir un prix négocié valide pour le stock cassé."
            );
            return "redirect:/commands/new";
        }

        Panier panier = servPanier.checkPanierExi();

        // Vérifier le stock correspondant au type choisi.
        int qteDispo = this.servCommande.checkProductInStock(produit, typeStock);

        if (qteDispo == 0) {
            attributes.addFlashAttribute(
                    "error",
                    "Le produit " + produit.getRef()
                            + " est actuellement en rupture de stock (" + typeStock + ")."
            );
            attributes.addFlashAttribute("qteEnHold", 0);
            return "redirect:/commands/new";
        }

        if (quant > qteDispo) {
            int stockTotal = typeStock == TypeStock.CASSE
                    ? produit.getQuantiteCassee()
                    : produit.getQuantite();

            int qteEnHold = stockTotal - qteDispo;

            List<Commande> lcP = this.servCommande.findCommandProduitEx(produit);

            attributes.addFlashAttribute(
                    "error",
                    "Il existe juste " + qteDispo
                            + " pièce(s) de cette référence : "
                            + produit.getRef() + " en stock (" + typeStock + ")."
            );
            attributes.addFlashAttribute("qteEnHold", qteEnHold);
            attributes.addFlashAttribute("lcP", lcP);

            return "redirect:/commands/new";
        }

        // Ajouter au panier avec le type de stock et le prix négocié.
        // ServPanier regroupe automatiquement les lignes identiques.
        PanierItems panierItem = this.servPanier.addPItem(
                produit,
                panier,
                quant,
                typeStock,
                prixUnitaire
        );

        if (panierItem == null) {
            attributes.addFlashAttribute(
                    "error",
                    "Problème lors de l'ajout au panier."
            );
        } else {
            attributes.addFlashAttribute(
                    "success",
                    quant + " " + produit.getName() + " ajouté(s) au panier."
            );
        }

        return "redirect:/commands/new";
    }
    @GetMapping("/delete-item-panier/{id}")
    public String deleteItem(@PathVariable("id") int id){
        this.servPanier.deleteItemById(id);
        return "redirect:/panier";
    }
    @GetMapping("/items/{id}/delete")
    public String deleteIt(@PathVariable("id") int id){
        this.servPanier.deleteItemById(id);
        return "redirect:/commands/new";
    }
    @GetMapping("/clear")
    public String clearCart(){
        this.servPanier.clearCart();
        return "redirect:/commands/new";
    }

}
