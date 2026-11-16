package org.ugop.app.infrastructure.persistence;

public enum Role {
    ADMIN,
    RESPONSABLE,
    ANIMATEUR,
    PARENT,
    COLLABORATOR,
    EXTERNAL_USER,
    USER // Ajout de la valeur pour correspondre aux données existantes en BDD
}