
package com.gharnata.controller;

import com.gharnata.entity.Client;
import com.gharnata.entity.Commande;
import com.gharnata.entity.Retour;
import com.gharnata.entity.dto.LigneCommandeRetourDTO;
import com.gharnata.enums.TypeStock;
import com.gharnata.service.ServClient;
import com.gharnata.service.ServCommande;
import com.gharnata.service.ServNotification;
import com.gharnata.service.ServProduit;
import com.gharnata.service.ServRetour;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/retours")
public class RetourController {

    private final ServRetour servRetour;
    private final ServClient servClient;
    private final ServCommande servCommande;
    private final ServNotification servNotification;
    private final ServProduit servProduit;

    public RetourController(
            ServRetour servRetour,
            ServClient servClient,
            ServCommande servCommande,
            ServNotification servNotification,
            ServProduit servProduit) {

        this.servRetour = servRetour;
        this.servClient = servClient;
        this.servCommande = servCommande;
        this.servNotification = servNotification;
        this.servProduit = servProduit;
    }

    @GetMapping("/client/{clientId}")
    public String historiqueClient(
            @PathVariable Long clientId,
            Model model) {

        Client client = servClient.getClientById(clientId);

        if (client == null) {
            return "redirect:/clients";
        }

        List<Retour> retours =
                servRetour.getRetoursByClient(clientId);

        model.addAttribute("client", client);
        model.addAttribute("retours", retours);
        model.addAttribute("notif", servNotification.nbNotif());
        model.addAttribute("cats", servProduit.getAllCats());

        model.addAttribute("breadcrumbs", List.of(
                "Gestion Commerciale",
                "Clients",
                "Historique des retours"
        ));

        return "gest/showRetours";
    }

    @GetMapping("/client/{clientId}/nouveau")
    public String nouveauRetour(
            @PathVariable Long clientId,
            Model model) {

        Client client = servClient.getClientById(clientId);

        if (client == null) {
            return "redirect:/clients";
        }

        List<Commande> commandesConfirmees =
                servCommande.getCommandsByClient(client)
                        .stream()
                        .filter(Commande::isConfirme)
                        .toList();

        model.addAttribute("client", client);
        model.addAttribute("commandes", commandesConfirmees);
        model.addAttribute("produits", servProduit.getProducts());
        model.addAttribute("typesStock", TypeStock.values());

        model.addAttribute("notif", servNotification.nbNotif());
        model.addAttribute("cats", servProduit.getAllCats());

        model.addAttribute("breadcrumbs", List.of(
                "Gestion Commerciale",
                "Clients",
                "Historique des retours",
                "Nouveau retour"
        ));

        return "gest/ajouterRetour";
    }

    @GetMapping("/{id}")
    public String detailsRetour(
            @PathVariable Long id,
            Model model) {

        Retour retour;

        try {
            retour = servRetour.getRetourById(id);
        } catch (IllegalArgumentException e) {
            return "redirect:/commands";
        }

        model.addAttribute("retour", retour);
        model.addAttribute(
                "affectations",
                servRetour.getAffectationsByRetour(id)
        );
        model.addAttribute("notif", servNotification.nbNotif());
        model.addAttribute("cats", servProduit.getAllCats());

        model.addAttribute("breadcrumbs", List.of(
                "Gestion Commerciale",
                "Retours",
                "Retour nº" + retour.getId()
        ));

        return "gest/retourDetails";
    }

    @GetMapping("/client/{clientId}/commande/{commandeId}/lignes")
    @ResponseBody
    public List<LigneCommandeRetourDTO> lignesRetournables(
            @PathVariable Long clientId,
            @PathVariable Long commandeId) {

        return servRetour.getLignesRetournablesByCommande(
                commandeId,
                clientId
        );
    }
}
