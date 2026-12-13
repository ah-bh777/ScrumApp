
package com.ISICOD.ScrumApp.Services;

import com.ISICOD.ScrumApp.DTOs.UserStory.UserStoryCreateDTO;
import com.ISICOD.ScrumApp.DTOs.UserStory.UserStoryResponseDTO;
import com.ISICOD.ScrumApp.DTOs.UserStory.UserStoryUpdateDTO;
import com.ISICOD.ScrumApp.Entities.UserStory;

import java.util.List;
import java.util.Optional;

public interface UserStoryService {

    UserStory createUserStory(UserStory userStory);

    Optional<UserStory> getUserStoryById(Integer id);

    UserStory updateUserStory(Integer id, UserStory userStory);

    void deleteUserStory(Integer id);

    List<UserStoryResponseDTO> getUserStoriesByEspace(Integer espaceId);

    UserStoryResponseDTO createUserStoryInEspace(
            Integer espaceId,
            UserStoryCreateDTO request
    );

    UserStoryResponseDTO getUserStoryDetails(Integer id);

    UserStoryResponseDTO updateUserStoryDetails(
            Integer id,
            UserStoryUpdateDTO request
    );
}
