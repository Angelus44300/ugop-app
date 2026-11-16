package org.ugop.app.api.exception;

public class RoomUnavailableException extends RuntimeException {

    public static final String DEFAULT_MESSAGE =
            "La salle demandée est indisponible sur ce créneau. Veuillez sélectionner un autre créneau ou une autre salle.";

    public RoomUnavailableException() {
        super(DEFAULT_MESSAGE);
    }

    public RoomUnavailableException(String message) {
        super(message);
    }
}
