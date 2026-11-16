package org.ugop.app.api.exception;

public class AnimatorScheduleConflictException extends RuntimeException {

    public AnimatorScheduleConflictException() {
        super("L'animateur est déjà affecté à une activité sur un créneau qui se chevauche.");
    }

    public AnimatorScheduleConflictException(String message) {
        super(message);
    }
}
