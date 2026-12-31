package de.mse.votee_backend.shared.interfaces;

import java.time.Instant;
import java.util.Objects;

/**
 * Serverseitige Benutzersitzung inklusive CSRF-Token.
 *
 * @param sessionId        kryptographisch zufällige Sitzungs-ID (für HttpOnly-Cookie)
 * @param nutzerId         ID des angemeldeten Kontos
 * @param benutzername     Anmeldename des Kontos
 * @param istAdministrator {@code true}, falls das angemeldete Konto Administrator-Rechte besitzt
 * @param csrfToken        kryptographisch zufälliges CSRF-Token für Formular-/HTMX-Anfragen
 * @param gueltigBis       Ablaufzeitpunkt der Sitzung
 */
public record Session(
        String sessionId,
        String nutzerId,
        String benutzername,
        boolean istAdministrator,
        String csrfToken,
        Instant gueltigBis) {

    public Session {
        Objects.requireNonNull(sessionId, "Session-ID darf nicht null sein.");
        Objects.requireNonNull(nutzerId, "Nutzer-ID darf nicht null sein.");
        Objects.requireNonNull(benutzername, "Benutzername darf nicht null sein.");
        Objects.requireNonNull(istAdministrator, "IstAdministrator darf nicht null sein.");
        Objects.requireNonNull(csrfToken, "CSRF-Token darf nicht null sein.");
        Objects.requireNonNull(gueltigBis, "Ablaufzeitpunkt darf nicht null sein.");
    }

    /**
     * Prüft, ob die Sitzung zum gegebenen Zeitpunkt abgelaufen ist.
     *
     * @param jetzt der aktuelle Zeitpunkt
     * @return {@code true}, falls die Sitzung abgelaufen ist
     */
    public boolean istAbgelaufen(Instant jetzt) {
        Objects.requireNonNull(jetzt, "Zeitpunkt darf nicht null sein.");
        return jetzt.isAfter(gueltigBis);
    }
}
