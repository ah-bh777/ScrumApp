package com.ISICOD.ScrumApp.Services;

public interface SprintCapacityService {

    int calculerCapacite(Integer espaceId, int dureeJours);

    void recalculerCapacitesEspace(Integer espaceId);
}