
package com.gharnata.repository;

import com.gharnata.entity.LigneCommande;
import com.gharnata.entity.LigneRetour;
import com.gharnata.entity.Retour;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RepLigneRetour extends JpaRepository<LigneRetour, Long> {

    // Toutes les lignes d'un retour
    List<LigneRetour> findAllByRetour(Retour retour);

    // Toutes les lignes de retour associées à une ligne de commande
    List<LigneRetour> findAllByLigneCommande(LigneCommande ligneCommande);

    // Quantité totale déjà retournée pour une ligne de commande
    @Query("""
        SELECT COALESCE(SUM(lr.quantite), 0)
        FROM LigneRetour lr
        WHERE lr.ligneCommande = :ligneCommande
    """)
    Long sumQuantiteRetournee(
            @Param("ligneCommande") LigneCommande ligneCommande
    );

    // Verrouillage d'une ligne de retour
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT lr FROM LigneRetour lr WHERE lr.id = :id")
    java.util.Optional<LigneRetour> findByIdForUpdate(
            @Param("id") Long id
    );

    boolean existsByLigneCommande(LigneCommande ligneCommande);
}
