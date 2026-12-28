
package com.gharnata.controller;

import com.gharnata.entity.Client;
import com.gharnata.entity.Retour;
import com.gharnata.service.ServClient;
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
    private final ServNotification servNotification;
    private final ServProduit servProduit;

    public RetourController(
            ServRetour servRetour,
            ServClient servClient,
            ServNotification servNotification,
            ServProduit servProduit) {

        this.servRetour = servRetour;
        this.servClient = servClient;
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
        model.addAttribute("affectations", servRetour.getAffectationsByRetour(id));
        model.addAttribute("notif", servNotification.nbNotif());
        model.addAttribute("cats", servProduit.getAllCats());

        model.addAttribute("breadcrumbs", List.of(
                "Gestion Commerciale",
                "Retours",
                "Retour nº" + retour.getId()
        ));

        return "gest/retourDetails";
    }
}
