package com.ISICOD.ScrumApp.Repositories;

import com.ISICOD.ScrumApp.Entities.Espace;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EspaceRepository extends JpaRepository<Espace, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Espace e WHERE e.id = :id")
    Optional<Espace> findByIdForUpdate(@Param("id") Integer id);
}