package org.ugop.app.application.service;

import org.springframework.stereotype.Service;
import org.ugop.app.infrastructure.persistence.RegistrationEntity;

@Service
public class NotificationService {

    public void sendAttendanceReminder(RegistrationEntity registration) {
        String childName = registration.getMember() != null
                ? registration.getMember().getFirstName()
                : "votre enfant";

        // Notification envoyée pour l'inscription validée
        System.out.printf("RAPPEL ENVOYÉ : Veuillez renseigner les présences prévisionnelles pour l'inscription de %s à l'activité '%s'.%n",
                childName, registration.getActivity().getTitle());
    }
}