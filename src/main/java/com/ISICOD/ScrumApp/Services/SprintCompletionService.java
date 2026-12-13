package com.ISICOD.ScrumApp.Services;

import com.ISICOD.ScrumApp.Entities.Sprint;

public interface SprintCompletionService {

    Sprint complete(Integer sprintId);
}