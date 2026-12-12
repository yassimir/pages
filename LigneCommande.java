package com.gharnata.entity;

import com.gharnata.enums.TypeStock;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "ligneCommande")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LigneCommande {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    @Column(name = "quantite")
    private int quantity;
    @Enumerated(EnumType.STRING)
    @Column(name = "type_stock", nullable = false, length = 10,
            columnDefinition = "varchar(10) default 'NORMAL'")
    private TypeStock typeStock = TypeStock.NORMAL;
    @JoinColumn(name = "idProduit")
    private long productId;
    @Column(name = "reference")
    private String ref;
    @Column(name = "nom_produit")
    private String productName;
    @Column(name = "prix_vente")
    private BigDecimal prixVente;
    @Column(name = "montant", precision = 12, scale = 2, nullable = false)
    private BigDecimal montant = BigDecimal.ZERO;
    @ManyToOne
    @JoinColumn(name = "idCommande")
    private Commande commande;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public long getProductId() {
        return productId;
    }

    public void setProductId(long productId) {
        this.productId = productId;
    }

    public String getRef() {
        return ref;
    }

    public void setRef(String ref) {
        this.ref = ref;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public BigDecimal getPrixVente() {
        return prixVente;
    }

    public void setPrixVente(BigDecimal prixVente) {
        this.prixVente = prixVente;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public Commande getCommande() {
        return commande;
    }

    public void setCommande(Commande commande) {
        this.commande = commande;
    }

    public TypeStock getTypeStock() {
        return typeStock;
    }

    public void setTypeStock(TypeStock typeStock) {
        this.typeStock = typeStock;
    }
}
