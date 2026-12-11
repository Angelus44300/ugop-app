# ==============================================================================
# SUITE DE TESTS FONCTIONNELS CHAINES HURL - ETAT DES LIEUX COMPLET API UGOP
# Cible : http://localhost:8080
# Execution : hurl --test healthy\health.hurl
# ==============================================================================

# ------------------------------------------------------------------------------
# PHASE 1 : AUTHENTIFICATION & COMPTES (/api/v1/auth)
# Objectif : Verifier l'inscription, la connexion et capturer le token JWT
# ------------------------------------------------------------------------------

# 1.1 Creation d'un compte externe (POST /api/v1/auth/register)
POST http://localhost:8080/api/v1/auth/register
Content-Type: application/json
{
  "username": "user_{{newUuid}}",
  "email": "e2e_{{newUuid}}@example.com",
  "password": "MonSuperMotDePasse123!",
  "firstName": "Jean",
  "lastName": "Dupont",
  "phone": "0612345678"
}
HTTP/1.1 201


# 1.2 Connexion utilisateur & capture du token JWT (POST /api/v1/auth/login)
# Adaptez l'email, le mot de passe et le chemin JSONPath ($.token / $.accessToken) selon votre DTO de reponse
POST http://localhost:8080/api/v1/auth/login
Content-Type: application/json
{
  "email": "admin@example.com",
  "password": "AdminPassword123!"
}
HTTP/1.1 200
[Captures]
token: jsonpath "$.token"


# 1.3 Consulter la liste des comptes utilisateurs - ADMIN (GET /api/v1/auth/users)
GET http://localhost:8080/api/v1/auth/users
Authorization: Bearer {{token}}
HTTP/1.1 200


# 1.4 Creation d'un collaborateur interne - ADMIN (POST /api/v1/auth/collaborators)
POST http://localhost:8080/api/v1/auth/collaborators
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "username": "collab_{{newUuid}}",
  "email": "collab_{{newUuid}}@example.com",
  "password": "CollabPassword123!",
  "firstName": "Claire",
  "lastName": "Martin",
  "phone": "0623456789",
  "role": "ANIMATOR"
}
HTTP/1.1 201
[Captures]
collaboratorId: jsonpath "$.id"


# 1.5 Activation / Desactivation d'un compte - ADMIN (PATCH /api/v1/auth/users/{userId}/status)
PATCH http://localhost:8080/api/v1/auth/users/{{collaboratorId}}/status
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "active": true
}
HTTP/1.1 200


# 1.6 Parcours mot de passe : oubli / definition / confirmation
POST http://localhost:8080/api/v1/auth/forgot-password
Content-Type: application/json
{
  "email": "user@example.com"
}
HTTP/1.1 200

POST http://localhost:8080/api/v1/auth/set-password
Content-Type: application/json
{
  "token": "sample-activation-token",
  "password": "NouveauMotDePasse123!"
}
HTTP/1.1 200

POST http://localhost:8080/api/v1/auth/reset-password-confirm
Content-Type: application/json
{
  "token": "sample-reset-token",
  "newPassword": "AutreMotDePasse123!"
}
HTTP/1.1 200


# ------------------------------------------------------------------------------
# PHASE 2 : ADHERENTS (/api/v1/members)
# Objectif : Lister, creer, consulter, valider, modifier et telecharger le formulaire
# ------------------------------------------------------------------------------

# 2.1 Lister les adherents (GET /api/v1/members)
GET http://localhost:8080/api/v1/members
Authorization: Bearer {{token}}
HTTP/1.1 200


# 2.2 Creer un adherent & capturer son ID (POST /api/v1/members)
POST http://localhost:8080/api/v1/members
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "firstName": "Lucas",
  "lastName": "Bernard",
  "birthDate": "2015-05-12",
  "email": "lucas_{{newUuid}}@example.com",
  "phone": "0634567890",
  "address": "10 Rue de la Paix",
  "city": "Nantes",
  "postalCode": "44000"
}
HTTP/1.1 201
[Captures]
memberId: jsonpath "$.id"


# 2.3 Obtenir un adherent par ID (GET /api/v1/members/{id})
GET http://localhost:8080/api/v1/members/{{memberId}}
Authorization: Bearer {{token}}
HTTP/1.1 200


# 2.4 Mettre a jour un adherent (PUT /api/v1/members/{id})
PUT http://localhost:8080/api/v1/members/{{memberId}}
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "firstName": "Lucas",
  "lastName": "Bernard-MisAJour",
  "birthDate": "2015-05-12",
  "email": "lucas_maj_{{newUuid}}@example.com",
  "phone": "0634567899",
  "address": "12 Rue de la Paix",
  "city": "Nantes",
  "postalCode": "44000"
}
HTTP/1.1 200


# 2.5 Valider une adhesion en attente (PATCH /api/v1/members/{id}/validate)
PATCH http://localhost:8080/api/v1/members/{{memberId}}/validate
Authorization: Bearer {{token}}
HTTP/1.1 200


# 2.6 Telecharger le formulaire d'inscription d'un adherent (GET /api/v1/members/{id}/registration-form)
GET http://localhost:8080/api/v1/members/{{memberId}}/registration-form
Authorization: Bearer {{token}}
HTTP/1.1 200


# ------------------------------------------------------------------------------
# PHASE 3 : COTISATIONS & REGLEMENTS (/api/v1/subscriptions)
# Objectif : Creer une cotisation, enregistrer un paiement et verifier l'historique
# ------------------------------------------------------------------------------

# 3.1 Creer une cotisation pour l'adherent (POST /api/v1/subscriptions)
POST http://localhost:8080/api/v1/subscriptions
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "memberId": "{{memberId}}",
  "season": "2026-2027",
  "amount": 120.00
}
HTTP/1.1 201
[Captures]
subscriptionId: jsonpath "$.id"


# 3.2 Obtenir les cotisations d'un adherent (GET /api/v1/subscriptions/member/{memberId})
GET http://localhost:8080/api/v1/subscriptions/member/{{memberId}}
Authorization: Bearer {{token}}
HTTP/1.1 200


# 3.3 Enregistrer un paiement (POST /api/v1/subscriptions/payments)
POST http://localhost:8080/api/v1/subscriptions/payments
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "subscriptionId": "{{subscriptionId}}",
  "amount": 120.00,
  "paymentMethod": "CARD"
}
HTTP/1.1 201


# 3.4 Lister les paiements d'une cotisation (GET /api/v1/subscriptions/{subscriptionId}/payments)
GET http://localhost:8080/api/v1/subscriptions/{{subscriptionId}}/payments
Authorization: Bearer {{token}}
HTTP/1.1 200


# ------------------------------------------------------------------------------
# PHASE 4 : ACTIVITES, SEANCES, ANIMATEURS & PRESENCES (/api/v1/activities)
# Objectif : Catalogue, creation d'activite/sejour, planification, publication et suivi
# ------------------------------------------------------------------------------

# 4.1 Rechercher les activites / consulter le catalogue public
GET http://localhost:8080/api/v1/activities
HTTP/1.1 200

GET http://localhost:8080/api/v1/activities/catalog
HTTP/1.1 200


# 4.2 Creer une activite & capturer son ID (POST /api/v1/activities)
POST http://localhost:8080/api/v1/activities
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "title": "Atelier Robotique E2E {{newUuid}}",
  "description": "Initiation ludique a la robotique",
  "category": "WORKSHOP",
  "capacity": 15
}
HTTP/1.1 201
[Captures]
activityId: jsonpath "$.id"


# 4.3 Consulter le detail et modifier l'activite
GET http://localhost:8080/api/v1/activities/{{activityId}}
Authorization: Bearer {{token}}
HTTP/1.1 200

PUT http://localhost:8080/api/v1/activities/{{activityId}}
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "title": "Atelier Robotique E2E Mis A Jour",
  "description": "Initiation avancee a la robotique",
  "category": "WORKSHOP",
  "capacity": 18
}
HTTP/1.1 200


# 4.4 Associer une salle et publier l'activite
# Remplacez 1 par un roomId existant en base si necessaire
PATCH http://localhost:8080/api/v1/activities/{{activityId}}/room/1
Authorization: Bearer {{token}}
HTTP/1.1 200

PATCH http://localhost:8080/api/v1/activities/{{activityId}}/publish
Authorization: Bearer {{token}}
HTTP/1.1 200


# 4.5 Gestion des animateurs sur l'activite
GET http://localhost:8080/api/v1/activities/{{activityId}}/animators/available
Authorization: Bearer {{token}}
HTTP/1.1 200

GET http://localhost:8080/api/v1/activities/{{activityId}}/animators/status
Authorization: Bearer {{token}}
HTTP/1.1 200

# Remplacez 1 par un animatorId existant en base si necessaire
POST http://localhost:8080/api/v1/activities/{{activityId}}/animators/1
Authorization: Bearer {{token}}
HTTP/1.1 200

PUT http://localhost:8080/api/v1/activities/{{activityId}}/animators
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "animatorIds": [1]
}
HTTP/1.1 200


# 4.6 Planifier une seance & capturer sessionId (POST /api/v1/activities/{id}/sessions)
POST http://localhost:8080/api/v1/activities/{{activityId}}/sessions
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "startDateTime": "2026-12-15T14:00:00",
  "endDateTime": "2026-12-15T16:00:00",
  "location": "Salle A"
}
HTTP/1.1 201
[Captures]
sessionId: jsonpath "$.id"


# 4.7 Animateurs, ouverture des inscriptions et presences sur la seance
GET http://localhost:8080/api/v1/activities/sessions/{{sessionId}}/available-animators
Authorization: Bearer {{token}}
HTTP/1.1 200

PUT http://localhost:8080/api/v1/activities/sessions/{{sessionId}}/animators
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "animatorIds": [1]
}
HTTP/1.1 200

PATCH http://localhost:8080/api/v1/activities/sessions/{{sessionId}}/open-registrations
Authorization: Bearer {{token}}
HTTP/1.1 200

POST http://localhost:8080/api/v1/activities/sessions/{{sessionId}}/attendance/generate
Authorization: Bearer {{token}}
HTTP/1.1 200

GET http://localhost:8080/api/v1/activities/sessions/{{sessionId}}/attendance
Authorization: Bearer {{token}}
HTTP/1.1 200

PUT http://localhost:8080/api/v1/activities/sessions/{{sessionId}}/attendance
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "attendances": []
}
HTTP/1.1 200


# 4.8 Autres endpoints activites : liste de presence par date, Cafe des parents, Sejour, Annulation
POST http://localhost:8080/api/v1/activities/{{activityId}}/attendance-list
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "date": "2026-12-15"
}
HTTP/1.1 200

POST http://localhost:8080/api/v1/activities/{{activityId}}/cafe-parents/sessions
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "startDateTime": "2026-12-18T09:30:00",
  "endDateTime": "2026-12-18T11:30:00"
}
HTTP/1.1 201

POST http://localhost:8080/api/v1/activities/stays
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "title": "Sejour Montagne Hiver {{newUuid}}",
  "description": "Sejour vacances d'hiver",
  "startDate": "2027-02-15",
  "endDate": "2027-02-20",
  "capacity": 24
}
HTTP/1.1 201

PATCH http://localhost:8080/api/v1/activities/{{activityId}}/cancel
Authorization: Bearer {{token}}
HTTP/1.1 200


# ------------------------------------------------------------------------------
# PHASE 5 : INSCRIPTIONS AUX ACTIVITES (/api/v1/registrations)
# Objectif : Creer une inscription, consulter, modifier parent, valider/refuser
# ------------------------------------------------------------------------------

# 5.1 Lister les inscriptions (GET /api/v1/registrations)
GET http://localhost:8080/api/v1/registrations
Authorization: Bearer {{token}}
HTTP/1.1 200


# 5.2 Creer une inscription & capturer registrationId (POST /api/v1/registrations)
POST http://localhost:8080/api/v1/registrations
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "memberId": "{{memberId}}",
  "activityId": "{{activityId}}",
  "type": "ANNUAL"
}
HTTP/1.1 201
[Captures]
registrationId: jsonpath "$.id"


# 5.3 Consulter par ID et par famille (remplacez 1 par un familyId valide si necessaire)
GET http://localhost:8080/api/v1/registrations/{{registrationId}}
Authorization: Bearer {{token}}
HTTP/1.1 200

GET http://localhost:8080/api/v1/registrations/family/1
Authorization: Bearer {{token}}
HTTP/1.1 200


# 5.4 Modification par le parent & validation/refus par Responsable/Admin
PUT http://localhost:8080/api/v1/registrations/{{registrationId}}/parent-update
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "notes": "Mise a jour avant validation"
}
HTTP/1.1 200

PUT http://localhost:8080/api/v1/registrations/{{registrationId}}/status
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "status": "VALIDATED"
}
HTTP/1.1 200


# ------------------------------------------------------------------------------
# PHASE 6 : PLANNING ET PRESENCES PREVISIONNELLES (/api/v1/plannings)
# ------------------------------------------------------------------------------

GET http://localhost:8080/api/v1/plannings/registration/{{registrationId}}
Authorization: Bearer {{token}}
HTTP/1.1 200

POST http://localhost:8080/api/v1/plannings/registration/{{registrationId}}
Authorization: Bearer {{token}}
Content-Type: application/json
{
  "plannedDates": ["2026-12-15"]
}
HTTP/1.1 200


# ------------------------------------------------------------------------------
# PHASE 7 : DASHBOARD & STATISTIQUES (/api/v1/dashboard)
# ------------------------------------------------------------------------------

GET http://localhost:8080/api/v1/dashboard/stats
Authorization: Bearer {{token}}
HTTP/1.1 200


# ------------------------------------------------------------------------------
# PHASE 8 : NETTOYAGE & DECONNEXION
# Objectif : Supprimer l'adherent de test (ADMIN) et verifier la deconnexion
# ------------------------------------------------------------------------------

DELETE http://localhost:8080/api/v1/members/{{memberId}}
Authorization: Bearer {{token}}
HTTP/1.1 200

POST http://localhost:8080/api/v1/auth/logout
Authorization: Bearer {{token}}
HTTP/1.1 200