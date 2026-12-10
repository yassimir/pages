package com.gharnata.controller;

import com.gharnata.entity.*;
import com.gharnata.entity.dto.PaiementDetailsDTO;
import com.gharnata.service.*;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.ArrayList;
import java.util.TreeSet;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;


@Controller
@RequestMapping("/payments")
public class PaymentController {

    private static final Set<String> MODES_PAIEMENT =
            Set.of("Virement", "Chèque", "Espèces", "Effet");


    private final ServClient servClient;
    private final ServPaiement servPaiement;
    private final ServNotification servNotification;
    private final ServFacture servFacture;
    private final ServCommande servCommande;
    private final ServParametre servParametre;

    public PaymentController(
            ServClient servClient,
            ServPaiement servPaiement,
            ServNotification servNotification,
            ServFacture servFacture,
            ServCommande servCommande,
            ServParametre servParametre) {

        this.servClient = servClient;
        this.servPaiement = servPaiement;
        this.servNotification = servNotification;
        this.servFacture = servFacture;
        this.servCommande = servCommande;
        this.servParametre = servParametre;
    }


    /*@GetMapping("/show-payments")
    public String showPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        Pageable pageable = PageRequest.of(page, size);

        Page<Paiement> paiements =
                servPaiement.getPaiementsPagines(pageable);

        model.addAttribute("payments", paiements);
        model.addAttribute("notif", servNotification.nbNotif());

        return "gest/paymentManagement";
    }*/
    @GetMapping("/modify")
    public String modifyPayment(Model model) {
        model.addAttribute("notif", servNotification.nbNotif());
        model.addAttribute("paiement", new Paiement());
        return "gest/modifyPayment";
    }

    private List<Integer> construirePagination(Page<?> page) {

        int totalPages = page.getTotalPages();

        if (totalPages <= 0) {
            return List.of();
        }

        int currentPage = page.getNumber();

        TreeSet<Integer> pages = new TreeSet<>();

        // Toujours afficher la première et la dernière page
        pages.add(0);
        pages.add(totalPages - 1);

        // Afficher deux pages avant et deux pages après la page actuelle
        for (int i = Math.max(1, currentPage - 2);
             i <= Math.min(totalPages - 2, currentPage + 2);
             i++) {

            pages.add(i);
        }

        List<Integer> resultat = new ArrayList<>();

        int precedente = -1;

        for (Integer numero : pages) {

            if (precedente != -1 && numero - precedente > 1) {

                if (numero - precedente == 2) {
                    // Une seule page manquante : on l'affiche directement
                    resultat.add(precedente + 1);
                } else {
                    // Plusieurs pages manquantes : afficher ...
                    resultat.add(-1);
                }
            }

            resultat.add(numero);
            precedente = numero;
        }

        return resultat;
    }

    @GetMapping
    public String showPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String method,
            Model model) {


        page = Math.max(page, 0);

        size = servParametre.getProduitsParPage();
        size = Math.min(Math.max(size, 1), 100);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "id")
        );

        Page<Paiement> paiements = servPaiement.rechercherPaiements(
                q, status, method, pageable
        );

        ajouterStatistiquesPaiements(model);

        model.addAttribute("payments", paiements);
        model.addAttribute("pageNumbers", construirePagination(paiements));
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("method", method);
        model.addAttribute("notif", servNotification.nbNotif());
        model.addAttribute("breadcrumbs", List.of(
                "Gestion Commerciale",
                "Paiements"
        ));

        return "gest/paymentManagement";
    }
    @GetMapping("/search")
    public String rechercherPaiements(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String method,
            Model model) {

        page = Math.max(page, 0);

        size = servParametre.getProduitsParPage();
        size = Math.min(Math.max(size, 1), 100);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "id")
        );

        Page<Paiement> paiements =
                servPaiement.rechercherPaiements(
                        q, status, method, pageable
                );

        // Éviter une page vide si le nombre de résultats diminue
        if (paiements.getTotalPages() > 0 &&
                page >= paiements.getTotalPages()) {

            pageable = PageRequest.of(
                    paiements.getTotalPages() - 1,
                    size,
                    Sort.by(Sort.Direction.DESC, "id")
            );

            paiements = servPaiement.rechercherPaiements(
                    q, status, method, pageable
            );
        }

        model.addAttribute("payments", paiements);
        model.addAttribute("pageNumbers", construirePagination(paiements));
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("method", method);

        return "gest/paymentManagement :: paymentResults";
    }
    @GetMapping("/{id}/details")
    @ResponseBody
    public PaiementDetailsDTO getPaymentDetails(@PathVariable Long id) {

        Paiement paiement = servPaiement.getPaiementAvecDetails(id);

        Compte compte = paiement.getCompte();
        Image justificatif = paiement.getJustificatif();

        return new PaiementDetailsDTO(
                paiement.getId(),

                paiement.getClient().getSte(),
                paiement.getClient().getTel(),

                paiement.getDatePay(),
                paiement.getMontant(),
                paiement.getModPai(),
                paiement.isConfirmed(),

                compte != null ? compte.getNom() : null,
                compte != null ? compte.getType().name() : null,

                justificatif != null
                        ? "/products/images/" + justificatif.getId()
                        : null,

                justificatif != null
                        ? justificatif.getTypeMime()
                        : null
        );
    }

    @PostMapping("/{id}/confirm")
    public String confirmerPaiement(
            @PathVariable Long id,
            RedirectAttributes attributes) {

        try {
            servPaiement.confirmerPaiement(id);

            attributes.addFlashAttribute(
                    "success",
                    "Le paiement #" + id + " a été confirmé avec succès."
            );

        } catch (EntityNotFoundException e) {

            attributes.addFlashAttribute(
                    "error",
                    "Paiement introuvable."
            );

        } catch (IllegalArgumentException | IllegalStateException e) {

            attributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/payments";
    }



    /*
     * Paiement global du crédit d'un client.
     *
     * Le paiement n'est associé directement à aucune commande.
     * Il pourra ensuite être affecté à une ou plusieurs commandes.
     */

    @PostMapping("/pay-global")
    public String payment(@RequestParam("montant") BigDecimal montant,
                          @RequestParam("idC") long idC,
                          @RequestParam("compteId") Long compteId,
                          @RequestParam("modPai") String modePaiement,
                          @RequestParam("pInfo") String pInfo,
                          @RequestParam(value = "dateEcheance", required = false)
                              @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateEcheance,
                          @RequestParam(value = "justificatif", required = false) MultipartFile justificatif,
                          RedirectAttributes attributes) {

        Client client = servClient.getClientById(idC);
        if (client == null) {
            attributes.addFlashAttribute("error", "Client introuvable.");
            return "redirect:/clients";
        }

        String retour = "redirect:/clients/"+client.getId()+"/details";

        if (montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            attributes.addFlashAttribute(
                    "error",
                    "Le montant doit être supérieur à zéro."
            );
            return retour;
        }
        if (!MODES_PAIEMENT.contains(modePaiement)) {
            attributes.addFlashAttribute("error", "Mode de paiement invalide.");
            return retour;
        }
        if (pInfo != null && pInfo.length() > 150) {
            attributes.addFlashAttribute("error", "Les détails du paiement sont trop longs (150 caractères maximum).");
            return retour;
        }
        String mdP = modePaiement + ((pInfo == null || pInfo.isBlank()) ? "" : " - " + pInfo.trim());;
        String description = "Paiement global - " + mdP;

        try {
            servPaiement.payerCreditClient(client, montant,compteId, mdP, description, dateEcheance, justificatif);
            attributes.addFlashAttribute(
                    "success",
                    "Paiement enregistré. Il est en attente de confirmation."
            );
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributes.addFlashAttribute("error", e.getMessage());
        }
        return retour;
    }


    @PostMapping("/pay-cmd")
    public String paycmd(
            @RequestParam("montant") BigDecimal montant,
            @RequestParam("id") long idCommande,
            @RequestParam("compteId") Long compteId,
            @RequestParam("client_id") Long clientId,
            @RequestParam("modPai") String modePaiement,
            @RequestParam("pInfo") String pInfo,
            @RequestParam(value = "dateEcheance", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateEcheance,
            @RequestParam(value = "justificatif", required = false) MultipartFile justificatif,
            RedirectAttributes attributes) {

        Commande commande = servCommande.findCommandById(idCommande);

        if (commande == null) {
            attributes.addFlashAttribute("error", "Commande introuvable.");
            return "redirect:/clients/"+clientId+"/details";
        }

        try {
            if (commande.getClient() == null
                    || !commande.getClient().getId().equals(clientId)) {
                throw new IllegalArgumentException(
                        "La commande n'appartient pas à ce client."
                );
            }

            if (!MODES_PAIEMENT.contains(modePaiement)) {
                throw new IllegalArgumentException("Mode de paiement invalide.");
            }

            if (pInfo != null && pInfo.length() > 150) {
                throw new IllegalArgumentException(
                        "Les détails du paiement sont trop longs (150 caractères maximum)."
                );
            }

            String mdP = modePaiement
                    + ((pInfo == null || pInfo.isBlank())
                    ? ""
                    : " - " + pInfo.trim());

            servPaiement.payerCommande(
                    commande,
                    montant,
                    compteId,
                    mdP,
                    "Paiement de la commande n°" + commande.getId()
                            + " - " + commande.getClient().getSte(),
                    dateEcheance,
                    justificatif
            );

            attributes.addFlashAttribute(
                    "success",
                    "Paiement enregistré en attente de confirmation. Aucune facture n'a été générée."
            );

            return "redirect:/commands/"+commande.getId()+"/details";

        } catch (IllegalArgumentException | IllegalStateException e) {
            attributes.addFlashAttribute("error", e.getMessage());

            return "redirect:/commands/"+commande.getId()+"/details";
        }
    }


    @PostMapping("{id}/facture")   // POST : la facture est créée en base
    public String genererFacturePaiement(@PathVariable Long id,
                                         @RequestParam(value = "categories", required = false) List<Long> categories,
                                         @RequestParam(value = "tmp", required = false) String tmp,
                                         HttpServletResponse response,
                                         RedirectAttributes attributes) throws Exception {
        Paiement paiement = servPaiement.getPaiementById(id);
        if (paiement == null) {
            attributes.addFlashAttribute("error", "Paiement introuvable.");
            return "redirect:/clients";
        }
        String retour = "redirect:/payments/" + paiement.getClient().getId();

        if (paiement.getFacture() != null) {
            attributes.addFlashAttribute("error", "Une facture existe déjà pour ce paiement.");
            return retour;
        }

        try {
            Facture facture;
            if (paiement.getCommande() != null) {
                facture = servFacture.creerFactureDepuisCommande(paiement, paiement.getCommande());
            } else {
                if (categories == null || categories.isEmpty()) {
                    attributes.addFlashAttribute("error", "Sélectionnez au moins une catégorie.");
                    return retour;
                }
                facture = servFacture.creerFactureGlobale(paiement, categories); // à écrire selon ta réponse
            }
            servFacture.genererFacture(facture, tmp, response);
            return null;
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributes.addFlashAttribute("error", e.getMessage());
            return retour;
        }
    }

    private void ajouterStatistiquesPaiements(Model model) {
        model.addAllAttributes(servPaiement.obtenirStatistiquesPaiements());
    }
}
