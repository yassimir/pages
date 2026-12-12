
package com.gharnata.repository;

import com.gharnata.entity.Client;
import com.gharnata.entity.dto.ClientDTO;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RepClient extends JpaRepository<Client, Long> {

    Client findByIce(String ice);

    @Query("""
        SELECT new com.gharnata.entity.dto.ClientDTO(c.ste, c.ice)
        FROM Client c
        """)
    List<ClientDTO> findAllClientDTO();

    /**
     * Recherche des clients actifs pour l'autocomplétion.
     */
    @Query("""
        SELECT c
        FROM Client c
        WHERE c.suprimme = false
          AND (
              LOWER(COALESCE(c.ste, '')) LIKE LOWER(CONCAT('%', :query, '%'))
              OR LOWER(COALESCE(c.ice, '')) LIKE LOWER(CONCAT('%', :query, '%'))
              OR LOWER(COALESCE(c.tel, '')) LIKE LOWER(CONCAT('%', :query, '%'))
          )
        ORDER BY c.ste
        """)
    List<Client> searchClients(@Param("query") String query);

    /**
     * Liste paginée des clients actifs avec recherche et filtre par type.
     */
    @Query(
            value = """
            SELECT c
            FROM Client c
            WHERE c.suprimme = false
              AND (
                  :query IS NULL
                  OR :query = ''
                  OR LOWER(COALESCE(c.ste, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                  OR LOWER(COALESCE(c.ice, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                  OR LOWER(COALESCE(c.tel, '')) LIKE LOWER(CONCAT('%', :query, '%'))
              )
              AND (
                  :type IS NULL
                  OR :type = ''
                  OR c.type = :type
              )
            ORDER BY c.ste ASC
            """,
            countQuery = """
            SELECT COUNT(c)
            FROM Client c
            WHERE c.suprimme = false
              AND (
                  :query IS NULL
                  OR :query = ''
                  OR LOWER(COALESCE(c.ste, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                  OR LOWER(COALESCE(c.ice, '')) LIKE LOWER(CONCAT('%', :query, '%'))
                  OR LOWER(COALESCE(c.tel, '')) LIKE LOWER(CONCAT('%', :query, '%'))
              )
              AND (
                  :type IS NULL
                  OR :type = ''
                  OR c.type = :type
              )
            """
    )
    Page<Client> findClientsActifs(
            @Param("query") String query,
            @Param("type") String type,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Client c WHERE c.id = :id")
    java.util.Optional<Client> findByIdForUpdate(@Param("id") Long id);

    long countBySuprimmeFalse();
}
