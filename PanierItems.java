package com.gharnata.entity;

import com.gharnata.enums.TypeStock;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "panierItems")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PanierItems {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @ManyToOne
    @JoinColumn(name = "idProduit", referencedColumnName = "id")
    private Produit produit;
    @Column(name = "quantite")
    private int quantite;
    @Enumerated(EnumType.STRING)
    @Column(name = "type_stock", nullable = false, length = 10,
            columnDefinition = "varchar(10) default 'NORMAL'")
    private TypeStock typeStock = TypeStock.NORMAL;

    @Column(name = "prix_unitaire", precision = 12, scale = 2)
    private BigDecimal prixUnitaire;
    @Column(name = "montant", precision = 12, scale = 2)
    private BigDecimal montant = BigDecimal.ZERO;
    @ManyToOne
    @JoinColumn(name = "idPanier", referencedColumnName = "id")
    private Panier panier;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Produit getProduit() {
        return produit;
    }

    public void setProduit(Produit produit) {
        this.produit = produit;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public Panier getPanier() {
        return panier;
    }

    public void setPanier(Panier panier) {
        this.panier = panier;
    }

    public TypeStock getTypeStock() {
        return typeStock;
    }

    public void setTypeStock(TypeStock typeStock) {
        this.typeStock = typeStock;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = prixUnitaire;
    }
}
