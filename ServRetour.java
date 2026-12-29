
package com.gharnata.service;

import com.gharnata.entity.*;
import com.gharnata.entity.dto.LigneCommandeRetourDTO;
import com.gharnata.entity.dto.LigneRetourRequest;
import com.gharnata.entity.dto.RetourRequest;
import com.gharnata.enums.TypeStock;
import com.gharnata.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Service
public class ServRetour {

    private final RepRetour repRetour;
    private final RepLigneRetour repLigneRetour;
    private final RepAffectationRetour repAffectationRetour;
    private final RepClient repClient;
    private final RepCommande repCommande;
    private final RepLigneCommand repLigneCommand;
    private final RepProduit repProduit;
    private final ServPaiement servPaiement;
    private final UtilisateurConnecteService utilisateurConnecteService;

    public ServRetour(
            RepRetour repRetour,
            RepLigneRetour repLigneRetour,
            RepAffectationRetour repAffectationRetour,
            RepClient repClient,
            RepCommande repCommande,
            RepLigneCommand repLigneCommand,
            RepProduit repProduit,
            ServPaiement servPaiement,
            UtilisateurConnecteService utilisateurConnecteService) {

        this.repRetour = repRetour;
        this.repLigneRetour = repLigneRetour;
        this.repAffectationRetour = repAffectationRetour;
        this.repClient = repClient;
        this.repCommande = repCommande;
        this.repLigneCommand = repLigneCommand;
        this.repProduit = repProduit;
        this.servPaiement = servPaiement;
        this.utilisateurConnecteService = utilisateurConnecteService;
    }

    @Transactional
    public Retour enregistrerRetour(RetourRequest request) {

        if (request == null || request.getClientId() == null) {
            throw new IllegalArgumentException(
                    "Le client est obligatoire."
            );
        }

        if (request.getLignes() == null || request.getLignes().isEmpty()) {
            throw new IllegalArgumentException(
                    "Le retour doit contenir au moins un produit."
            );
        }

        // 1. Verrouiller le client.
        Client client = repClient.findByIdForUpdate(request.getClientId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Client introuvable."
                ));

        // 2. Verrouiller les commandes confirmées du client
        // dans l'ordre croissant des identifiants.
        List<Commande> commandesClient =
                repCommande.findAllByClientAndConfirmeTrueOrderByIdAsc(client);

        List<Commande> commandesVerrouillees = new ArrayList<>();

        for (Commande commande : commandesClient) {
            Commande verrouillee = repCommande.findByIdForUpdate(commande.getId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Une commande du client est introuvable."
                    ));

            commandesVerrouillees.add(verrouillee);
        }

        // 3. Vérifier la commande d'origine, si elle est renseignée.
        Commande commandeOrigine = null;

        if (request.getCommandeId() != null) {

            commandeOrigine = commandesVerrouillees.stream()
                    .filter(c -> Objects.equals(c.getId(), request.getCommandeId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La commande d'origine est introuvable, "
                                    + "non confirmée ou n'appartient pas à ce client."
                    ));
        }

        // 4. Créer le retour.
        Retour retour = new Retour();
        retour.setClient(client);
        retour.setCommande(commandeOrigine);
        retour.setUtilisateur(
                utilisateurConnecteService.getUtilisateurConnecte()
        );
        retour.setDescription(request.getDescription());
        retour.setMontantTotal(BigDecimal.ZERO);
        retour.setMontantDeduit(BigDecimal.ZERO);
        retour.setMontantRestant(BigDecimal.ZERO);

        List<LigneRetour> lignesRetour = new ArrayList<>();
        BigDecimal montantTotal = BigDecimal.ZERO;

        // Verrouiller les lignes dans un ordre stable.
        List<LigneRetourRequest> demandes = request.getLignes()
                .stream()
                .sorted(Comparator
                        .comparing(
                                LigneRetourRequest::getProduitId,
                                Comparator.nullsLast(Long::compareTo)
                        )
                        .thenComparing(
                                LigneRetourRequest::getLigneCommandeId,
                                Comparator.nullsLast(Long::compareTo)
                        ))
                .toList();

        Set<Long> lignesCommandeDejaAjoutees = new HashSet<>();

        for (LigneRetourRequest demande : demandes) {

            if (demande.getLigneCommandeId() != null
                    && !lignesCommandeDejaAjoutees.add(
                    demande.getLigneCommandeId())) {

                throw new IllegalArgumentException(
                        "Une même ligne de commande ne peut pas apparaître "
                                + "plusieurs fois dans un retour."
                );
            }
        }

        // 5. Traiter chaque produit retourné.
        for (LigneRetourRequest demande : demandes) {

            if (demande.getProduitId() == null
                    || demande.getQuantite() <= 0
                    || demande.getTypeStockRetour() == null) {
                throw new IllegalArgumentException(
                        "Les informations d'une ligne de retour sont invalides."
                );
            }

            // Une commande d'origine impose une ligne de commande
            // pour chaque produit retourné.
            if (commandeOrigine != null
                    && demande.getLigneCommandeId() == null) {
                throw new IllegalArgumentException(
                        "Chaque produit doit être associé à sa ligne de commande d'origine."
                );
            }

            // Un retour sans commande ne doit pas référencer
            // une ligne de commande.
            if (commandeOrigine == null
                    && demande.getLigneCommandeId() != null) {
                throw new IllegalArgumentException(
                        "Une ligne de commande ne peut pas être renseignée "
                                + "pour un retour sans commande d'origine."
                );
            }

            // Verrouiller et vérifier la ligne de commande.
            LigneCommande ligneCommande = null;

            if (demande.getLigneCommandeId() != null) {

                ligneCommande = repLigneCommand
                        .findByIdForUpdate(demande.getLigneCommandeId())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Ligne de commande introuvable."
                        ));

                if (ligneCommande.getCommande() == null
                        || !Objects.equals(
                        ligneCommande.getCommande().getId(),
                        commandeOrigine.getId())) {
                    throw new IllegalArgumentException(
                            "La ligne ne correspond pas à la commande d'origine."
                    );
                }

                if (!Objects.equals(ligneCommande.getProductId(), demande.getProduitId())) {
                    throw new IllegalArgumentException(
                            "Le produit ne correspond pas à la ligne de commande."
                    );
                }

                Long quantiteDejaRetournee =
                        repLigneRetour.sumQuantiteRetournee(ligneCommande);

                if (quantiteDejaRetournee == null) {
                    quantiteDejaRetournee = 0L;
                }

                long quantiteRestante =
                        ligneCommande.getQuantity() - quantiteDejaRetournee;

                if (demande.getQuantite() > quantiteRestante) {
                    throw new IllegalStateException(
                            "La quantité retournée dépasse la quantité "
                                    + "encore disponible pour ce produit : "
                                    + ligneCommande.getProductName()
                    );
                }
            }

            // Verrouiller le produit avant de modifier son stock.
            Produit produit = repProduit
                    .findByIdForUpdate(demande.getProduitId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Produit introuvable."
                    ));

            if (produit.getPrixVente() == null
                    || produit.getPrixVente().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalStateException(
                        "Le prix de vente du produit est invalide."
                );
            }

            // Le retour est évalué au prix de vente actuel.
            BigDecimal prixUnitaire = produit.getPrixVente()
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal montantLigne = prixUnitaire
                    .multiply(BigDecimal.valueOf(demande.getQuantite()))
                    .setScale(2, RoundingMode.HALF_UP);

            LigneRetour ligneRetour = new LigneRetour();
            ligneRetour.setRetour(retour);
            ligneRetour.setProduit(produit);
            ligneRetour.setLigneCommande(ligneCommande);
            ligneRetour.setQuantite(demande.getQuantite());
            ligneRetour.setPrixUnitaire(prixUnitaire);
            ligneRetour.setMontant(montantLigne);
            ligneRetour.setTypeStockRetour(demande.getTypeStockRetour());
            ligneRetour.setNomProduit(produit.getName());
            ligneRetour.setReferenceProduit(produit.getRef());

            lignesRetour.add(ligneRetour);
            montantTotal = montantTotal.add(montantLigne);

            // Réintégrer le produit dans le type de stock choisi
            // lors de l'enregistrement du retour.
            if (demande.getTypeStockRetour() == TypeStock.NORMAL) {
                produit.setQuantite(
                        Math.addExact(
                                produit.getQuantite(),
                                demande.getQuantite()
                        )
                );
            } else if (demande.getTypeStockRetour() == TypeStock.CASSE) {
                produit.setQuantiteCassee(
                        Math.addExact(
                                produit.getQuantiteCassee(),
                                demande.getQuantite()
                        )
                );
            } else {
                throw new IllegalArgumentException(
                        "Type de stock retourné invalide."
                );
            }

            repProduit.save(produit);
        }

        // 6. Enregistrer le retour et ses lignes.
        montantTotal = montantTotal.setScale(2, RoundingMode.HALF_UP);

        retour.setLignes(lignesRetour);
        retour.setMontantTotal(montantTotal);
        retour.setMontantDeduit(BigDecimal.ZERO);
        retour.setMontantRestant(montantTotal);

        retour = repRetour.save(retour);

        // 7. Affecter automatiquement l'avoir aux dettes
        // des commandes confirmées, de la plus ancienne à la plus récente.
        BigDecimal montantAffecte = BigDecimal.ZERO;
        BigDecimal montantDisponible = montantTotal;

        for (Commande commande : commandesVerrouillees) {

            if (montantDisponible.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }

            BigDecimal resteAPayer =
                    servPaiement.getResteAPayer(commande);

            if (resteAPayer.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            BigDecimal montantAffectation =
                    montantDisponible.min(resteAPayer)
                            .setScale(2, RoundingMode.HALF_UP);

            if (montantAffectation.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            AffectationRetour affectation = new AffectationRetour();
            affectation.setRetour(retour);
            affectation.setCommande(commande);
            affectation.setMontant(montantAffectation);

            repAffectationRetour.save(affectation);

            montantAffecte = montantAffecte.add(montantAffectation);
            montantDisponible = montantDisponible.subtract(montantAffectation);
        }

        // 8. Mettre à jour le solde de l'avoir.
        retour.setMontantDeduit(
                montantAffecte.setScale(2, RoundingMode.HALF_UP)
        );

        retour.setMontantRestant(
                montantDisponible.max(BigDecimal.ZERO)
                        .setScale(2, RoundingMode.HALF_UP)
        );

        return repRetour.save(retour);
    }

    @Transactional(readOnly = true)
    public List<Retour> getRetoursByClient(Long clientId) {

        if (clientId == null) {
            throw new IllegalArgumentException("Le client est obligatoire.");
        }

        Client client = repClient.findById(clientId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Client introuvable."
                ));

        return repRetour.findAllByClientOrderByDateRetourDescIdDesc(client);
    }

    @Transactional(readOnly = true)
    public Retour getRetourById(Long retourId) {

        if (retourId == null) {
            throw new IllegalArgumentException("Le retour est obligatoire.");
        }

        return repRetour.findById(retourId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Retour introuvable."
                ));
    }

    @Transactional(readOnly = true)
    public List<AffectationRetour> getAffectationsByRetour(Long retourId) {

        if (retourId == null) {
            throw new IllegalArgumentException("Le retour est obligatoire.");
        }

        Retour retour = repRetour.findById(retourId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Retour introuvable."));

        return repAffectationRetour
                .findAllByRetourOrderByDateAffectationAsc(retour);
    }


    @Transactional(readOnly = true)
    public List<LigneCommandeRetourDTO> getLignesRetournablesByCommande(
            Long commandeId,
            Long clientId) {

        if (commandeId == null || clientId == null) {
            throw new IllegalArgumentException(
                    "La commande et le client sont obligatoires."
            );
        }

        Client client = repClient.findById(clientId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Client introuvable."
                ));

        Commande commande = repCommande.findById(commandeId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Commande introuvable."
                ));

        if (!Objects.equals(commande.getClient().getId(), client.getId())) {
            throw new IllegalArgumentException(
                    "Cette commande n'appartient pas à ce client."
            );
        }

        if (!commande.isConfirme()) {
            throw new IllegalArgumentException(
                    "Seules les commandes confirmées peuvent être retournées."
            );
        }

        List<LigneCommandeRetourDTO> resultats = new ArrayList<>();

        List<LigneCommande> lignes =
                repLigneCommand.findAllByCommande(commande);

        for (LigneCommande ligne : lignes) {

            Long quantiteRetournee =
                    repLigneRetour.sumQuantiteRetournee(ligne);

            if (quantiteRetournee == null) {
                quantiteRetournee = 0L;
            }

            long quantiteRestante =
                    ligne.getQuantity() - quantiteRetournee;

            if (quantiteRestante <= 0) {
                continue;
            }

            resultats.add(new LigneCommandeRetourDTO(
                    ligne.getId(),
                    ligne.getProductId(),
                    ligne.getProductName(),
                    ligne.getRef(),
                    ligne.getQuantity(),
                    quantiteRetournee,
                    quantiteRestante,
                    ligne.getTypeStock(),
                    ligne.getPrixVente()
            ));
        }

        return resultats;
    }

}
