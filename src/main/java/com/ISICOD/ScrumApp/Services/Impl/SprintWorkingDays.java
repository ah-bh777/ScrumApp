
package com.ISICOD.ScrumApp.Services.Impl;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class SprintWorkingDays {

    private SprintWorkingDays() {
    }

    public static boolean estJourOuvrable(LocalDate date) {
        DayOfWeek jour = date.getDayOfWeek();

        return jour != DayOfWeek.SATURDAY
                && jour != DayOfWeek.SUNDAY;
    }

    public static LocalDateTime calculerDateFin(
            LocalDateTime dateDebut,
            int dureeJours
    ) {

        if (dateDebut == null || dureeJours < 7) {
            throw new IllegalArgumentException(
                    "La date de début et une durée minimale de 7 jours ouvrés sont obligatoires"
            );
        }

        LocalDate date = dateDebut.toLocalDate();
        int joursComptes = 0;

        while (joursComptes < dureeJours) {

            if (estJourOuvrable(date)) {
                joursComptes++;
            }

            if (joursComptes < dureeJours) {
                date = date.plusDays(1);
            }
        }

        return LocalDateTime.of(
                date,
                dateDebut.toLocalTime()
        );
    }

    public static int compterJoursOuvrables(
            LocalDateTime dateDebut,
            LocalDateTime dateFin
    ) {

        if (dateDebut == null || dateFin == null) {
            throw new IllegalArgumentException(
                    "Les dates du sprint sont obligatoires"
            );
        }

        if (dateFin.isBefore(dateDebut)) {
            throw new IllegalArgumentException(
                    "La date de fin ne peut pas précéder la date de début"
            );
        }

        LocalDate date = dateDebut.toLocalDate();
        LocalDate fin = dateFin.toLocalDate();

        int joursOuvrables = 0;

        while (!date.isAfter(fin)) {

            if (estJourOuvrable(date)) {
                joursOuvrables++;
            }

            date = date.plusDays(1);
        }

        return joursOuvrables;
    }
}
