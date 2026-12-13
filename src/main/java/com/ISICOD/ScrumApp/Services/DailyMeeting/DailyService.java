package com.ISICOD.ScrumApp.Services.DailyMeeting;

import com.ISICOD.ScrumApp.DTOs.DailyMeeting.*;
import java.util.List;

public interface DailyService {

    DailyDTO getDaily(Integer sessionId);

    DailyDTO getActiveDaily(Integer espaceId);

    List<DailyStoryOptionDTO> getDailyStories(Integer sprintId);

    DailyDTO createDaily(Integer espaceId, Integer sprintId, DailySessionRequestDTO request);

    DailyDTO joinDaily(Integer sessionId, ParticipantJoinRequestDTO request);

    DailyDTO leaveDaily(Integer sessionId, Integer participantId);

    DailyDTO addContent(Integer sessionId, DailyContentRequestDTO request);

    DailyDTO updateContent(Integer sessionId, Integer dailyContentId, DailyContentUpdateDTO request);

    void deleteContent(Integer sessionId, Integer dailyContentId);

    DailyDTO resetMySubmission(Integer sessionId);

    DailyDTO updateSessionStatus(Integer sessionId, SessionStatusUpdateDTO request);

    DailyDTO submitDaily(Integer sessionId, DailySubmissionRequestDTO request);
}
