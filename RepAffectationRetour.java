
package com.gharnata.repository;

import com.gharnata.entity.AffectationRetour;
import com.gharnata.entity.Commande;
import com.gharnata.entity.Retour;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface RepAffectationRetour
        extends JpaRepository<AffectationRetour, Long> {

    // Affectations d'un retour
    List<AffectationRetour> findAllByRetourOrderByDateAffectationAsc(
            Retour retour
    );

    // Affectations reçues par une commande
    List<AffectationRetour> findAllByCommandeOrderByDateAffectationAsc(
            Commande commande
    );

    // Total des avoirs utilisés pour un retour
    @Query("""
        SELECT COALESCE(SUM(a.montant), 0)
        FROM AffectationRetour a
        WHERE a.retour = :retour
    """)
    BigDecimal sumMontantByRetour(@Param("retour") Retour retour);

    // Total des avoirs appliqués sur une commande
    @Query("""
        SELECT COALESCE(SUM(a.montant), 0)
        FROM AffectationRetour a
        WHERE a.commande = :commande
    """)
    BigDecimal sumMontantByCommande(@Param("commande") Commande commande);

    boolean existsByRetour(Retour retour);

    boolean existsByCommande(Commande commande);
}
