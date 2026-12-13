package com.ISICOD.ScrumApp.Repositories;

import com.ISICOD.ScrumApp.Entities.UserStory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserStoryRepository extends JpaRepository<UserStory, Integer> {

    List<UserStory> findByProductBacklogEspaceId(Integer espaceId);
}