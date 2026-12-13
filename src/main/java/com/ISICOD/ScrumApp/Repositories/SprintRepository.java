
package com.ISICOD.ScrumApp.Repositories;

import com.ISICOD.ScrumApp.Entities.Sprint;
import com.ISICOD.ScrumApp.Enums.StatutSprint;
import com.ISICOD.ScrumApp.Enums.RoleEspace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface SprintRepository extends JpaRepository<Sprint, Integer> {

    boolean existsByEspaceIdAndStatut(
            Integer espaceId,
            StatutSprint statut
    );

    List<Sprint> findByEspaceIdAndStatutIn(
            Integer espaceId,
            Collection<StatutSprint> statuts
    );

    @Query("""
            SELECT s
            FROM Sprint s
            JOIN Appartenance a
                ON a.espace.id = s.espace.id
            WHERE a.utilisateur.id = :utilisateurId
              AND (
                  s.statut <> :statutPlanifie
                  OR a.roleAttribue = :roleScrumMaster
              )
            ORDER BY
                CASE WHEN s.statut = :statutPlanifie
                    THEN 0 ELSE 1 END,
                s.commFinanceDeDate DESC NULLS LAST,
                s.creeA DESC,
                s.id DESC
            """)
    List<Sprint> findAccessibleSprints(
            @Param("utilisateurId") Integer utilisateurId,
            @Param("statutPlanifie") StatutSprint statutPlanifie,
            @Param("roleScrumMaster") RoleEspace roleScrumMaster
    );
}
