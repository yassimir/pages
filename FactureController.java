package com.gharnata.controller;

import com.gharnata.entity.*;
import com.gharnata.service.*;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/factures")
public class FactureController {

    private final ServCommande servCommande;
    private final ServFacture servFacture;
    private final ServProduit servProduit;
    private final ServClient servClient;
    private final ServNotification servNotification;
    private final ServPaiement servPaiement;
    private final ServBon servBon;

    public FactureController(
            ServCommande servCommande,
            ServFacture servFacture,
            ServProduit servProduit,
            ServClient servClient,
            ServNotification servNotification,
            ServPaiement servPaiement,
            ServBon servBon) {

        this.servCommande = servCommande;
        this.servFacture = servFacture;
        this.servProduit = servProduit;
        this.servClient = servClient;
        this.servNotification = servNotification;
        this.servPaiement = servPaiement;
        this.servBon = servBon;
    }




    @GetMapping("/creer-bon")
    public String creerBon() {

        this.servBon.creerBon(this.servCommande.findCommandById(5L));
        return null;

    }


    // =========================================================
    // FACTURES REELLES
    // =========================================================

    @GetMapping
    public String factures(Model model) {

        model.addAttribute("notif", servNotification.nbNotif());
        model.addAttribute("cats", servProduit.getAllCats());
        model.addAttribute("clients", servClient.getAllClients());
        model.addAttribute("breadcrumbs", List.of(
                "Gestion Commerciale",
                "Facturation",
                "Gestion des factures"
        ));

        return "gest/invoiceManagementV";
    }

    @PostMapping("/load-prods")
    public String generateFacture(
            @RequestParam int idCat,
            HttpServletResponse response,
            @RequestParam(required = false) String qt,
            @RequestParam(required = false) String pr) {

        if (idCat == 0) {

            servFacture.loadProds(
                    servProduit.getProducts(),
                    response,
                    qt,
                    pr
            );

        } else {

            servFacture.loadProds(
                    servProduit.getProductsByCat(idCat),
                    response,
                    qt,
                    pr
            );
        }

        return null;
    }

    @PostMapping("/generateBon")
    public String generateBon(
            @RequestParam("id") long id,
            @RequestParam(value = "rap", required = false) String rap,
            HttpServletResponse response) {

        Commande commande =
                servCommande.findCommandById(id);

        if (commande == null) {
            return "redirect:/error";
        }

        List<LigneCommande> lignes =
                servCommande.getLignesByCommande(
                        commande
                );

        servFacture.genererBon(
                commande,
                lignes,
                response,
                rap
        );

        return null;
    }

    @GetMapping("/download")
    public void telechargerFacture(
            @RequestParam Long id,
            @RequestParam(required = false) String tmp,
            HttpServletResponse response) throws Exception {

        Paiement paiement =
                servPaiement.getPaiementById(id);

        if (paiement == null) {
            throw new IllegalArgumentException(
                    "Paiement introuvable."
            );
        }

        Facture facture =
                servFacture.getFactureByPaiement(
                        paiement
                );

        if (facture == null) {
            throw new IllegalArgumentException(
                    "Aucune facture n'est associée à ce paiement."
            );
        }

        servFacture.genererFacture(
                facture,
                tmp,
                response
        );
    }


    // =========================================================
    // FACTURE SIMULEE
    // =========================================================

    @GetMapping("/sim-fac")
    public String simFac(Model model) {

        model.addAttribute("breadcrumbs", List.of(
                "Gestion Commerciale",
                "Facturation",
                "Simuler une facture"
        ));

        return "gest/simFac";
    }

    @PostMapping("/sim-fac")
    public String simFac(
            @RequestParam("ref") String ref,
            @RequestParam("quant") int quant,
            RedirectAttributes attributes) {

        if (quant <= 0) {

            attributes.addFlashAttribute(
                    "error",
                    "Veuillez choisir une quantité."
            );

            return "redirect:/factures/sim-fac";
        }

        Produit produit =
                servProduit.getProductByRef(ref);

        if (produit == null) {

            attributes.addFlashAttribute(
                    "error",
                    "Produit introuvable."
            );

            return "redirect:/factures/sim-fac";
        }

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        String userId =
                authentication.getName();


        return "redirect:/factures/sim-fac";
    }

    @PostMapping("/gen-sim-fac")
    public String genSimFac(
            @RequestParam("iceCl") String ice,
            @RequestParam("date") String date,
            @RequestParam("pInfo") String pInfo,
            RedirectAttributes attributes,
            HttpServletResponse response) {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        String userId =
                authentication.getName();



        return "redirect:/factures/sim-fac";
    }

    @GetMapping("/clear")
    public String videPage() {

        return "redirect:/factures/sim-fac";
    }

    @GetMapping("/{id}/delete-item-pasf")
    public String deleteIt(@PathVariable("id") int id) {

        return "redirect:/factures/sim-fac";
    }
}
