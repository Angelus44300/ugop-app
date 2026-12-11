docker exec -it ugop-postgres psql -U app_user -d app_db -c "UPDATE users SET role = 'ADMIN', enabled = true WHERE id = 9;"

@'
# ==============================================================================
# 0. AUTHENTIFICATION ADMIN & CAPTURE DU JETON
# ==============================================================================
POST http://localhost:8080/api/v1/auth/login
Content-Type: application/json
{
  "email": "verif.compte@asso.fr",
  "password": "PassAudit2026!"
}
HTTP 200
[Captures]
admin_token: jsonpath "$.token"

# ==============================================================================
# 1. AUTHENTIFICATION & COMPTES (9 endpoints)
# ==============================================================================
POST http://localhost:8080/api/v1/auth/set-password
Content-Type: application/json
{
  "token": "invalid-or-test-token",
  "password": "NewPassword123!"
}
HTTP *

POST http://localhost:8080/api/v1/auth/reset-password-confirm
Content-Type: application/json
{
  "token": "invalid-or-test-token",
  "password": "NewPassword123!"
}
HTTP *

POST http://localhost:8080/api/v1/auth/register
Content-Type: application/json
{
  "username": "audit_ext_user",
  "email": "audit.ext.999@example.com",
  "password": "PassAudit2026!",
  "firstName": "Audit",
  "lastName": "Externe",
  "phone": "0600000000"
}
HTTP *

POST http://localhost:8080/api/v1/auth/logout
Authorization: Bearer {{admin_token}}
HTTP *

POST http://localhost:8080/api/v1/auth/login
Content-Type: application/json
{
  "email": "verif.compte@asso.fr",
  "password": "MauvaisMotDePasse!"
}
HTTP 400

POST http://localhost:8080/api/v1/auth/forgot-password
Content-Type: application/json
{
  "email": "verif.compte@asso.fr"
}
HTTP *

POST http://localhost:8080/api/v1/auth/collaborators
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "username": "collab_audit",
  "email": "collab.audit.999@example.com",
  "password": "PassAudit2026!",
  "firstName": "Collab",
  "lastName": "Audit",
  "role": "ANIMATOR"
}
HTTP *

PATCH http://localhost:8080/api/v1/auth/users/9/status
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "enabled": true
}
HTTP *

GET http://localhost:8080/api/v1/auth/users
Authorization: Bearer {{admin_token}}
HTTP 200

# ==============================================================================
# 2. ADHERENTS (7 endpoints)
# ==============================================================================
GET http://localhost:8080/api/v1/members/1
Authorization: Bearer {{admin_token}}
HTTP *

PUT http://localhost:8080/api/v1/members/1
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "firstName": "Test",
  "lastName": "Adherent"
}
HTTP *

GET http://localhost:8080/api/v1/members
Authorization: Bearer {{admin_token}}
HTTP 200

POST http://localhost:8080/api/v1/members
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "firstName": "Nouveau",
  "lastName": "Membre"
}
HTTP *

PATCH http://localhost:8080/api/v1/members/1/validate
Authorization: Bearer {{admin_token}}
HTTP *

GET http://localhost:8080/api/v1/members/1/registration-form
Authorization: Bearer {{admin_token}}
HTTP *

DELETE http://localhost:8080/api/v1/members/999999
Authorization: Bearer {{admin_token}}
HTTP *

# ==============================================================================
# 3. ACTIVITES (20 endpoints)
# ==============================================================================
GET http://localhost:8080/api/v1/activities/catalog
Authorization: Bearer {{admin_token}}
HTTP 200

GET http://localhost:8080/api/v1/activities
Authorization: Bearer {{admin_token}}
HTTP 200

GET http://localhost:8080/api/v1/activities/1
Authorization: Bearer {{admin_token}}
HTTP *

POST http://localhost:8080/api/v1/activities
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "title": "Atelier Audit",
  "description": "Verification endpoint"
}
HTTP *

PUT http://localhost:8080/api/v1/activities/1
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "title": "Atelier Audit Modifie"
}
HTTP *

PUT http://localhost:8080/api/v1/activities/1/animators
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "animatorIds": [1]
}
HTTP *

POST http://localhost:8080/api/v1/activities/1/animators/1
Authorization: Bearer {{admin_token}}
HTTP *

GET http://localhost:8080/api/v1/activities/1/animators/status
Authorization: Bearer {{admin_token}}
HTTP *

GET http://localhost:8080/api/v1/activities/1/animators/available
Authorization: Bearer {{admin_token}}
HTTP *

POST http://localhost:8080/api/v1/activities/1/sessions
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "date": "2026-12-20"
}
HTTP *

POST http://localhost:8080/api/v1/activities/1/attendance-list
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "date": "2026-12-20"
}
HTTP *

POST http://localhost:8080/api/v1/activities/1/cafe-parents/sessions
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "date": "2026-12-20"
}
HTTP *

POST http://localhost:8080/api/v1/activities/stays
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "title": "Sejour Audit"
}
HTTP *

PATCH http://localhost:8080/api/v1/activities/1/room/1
Authorization: Bearer {{admin_token}}
HTTP *

PATCH http://localhost:8080/api/v1/activities/1/publish
Authorization: Bearer {{admin_token}}
HTTP *

PATCH http://localhost:8080/api/v1/activities/1/cancel
Authorization: Bearer {{admin_token}}
HTTP *

GET http://localhost:8080/api/v1/activities/sessions/1/attendance
Authorization: Bearer {{admin_token}}
HTTP *

PUT http://localhost:8080/api/v1/activities/sessions/1/attendance
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "presences": []
}
HTTP *

PUT http://localhost:8080/api/v1/activities/sessions/1/animators
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "animatorIds": [1]
}
HTTP *

POST http://localhost:8080/api/v1/activities/sessions/1/attendance/generate
Authorization: Bearer {{admin_token}}
HTTP *

PATCH http://localhost:8080/api/v1/activities/sessions/1/open-registrations
Authorization: Bearer {{admin_token}}
HTTP *

GET http://localhost:8080/api/v1/activities/sessions/1/available-animators
Authorization: Bearer {{admin_token}}
HTTP *

# ==============================================================================
# 4. INSCRIPTIONS AUX ACTIVITES (6 endpoints)
# ==============================================================================
GET http://localhost:8080/api/v1/registrations
Authorization: Bearer {{admin_token}}
HTTP 200

POST http://localhost:8080/api/v1/registrations
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "activityId": 1,
  "memberId": 1
}
HTTP *

GET http://localhost:8080/api/v1/registrations/1
Authorization: Bearer {{admin_token}}
HTTP *

PUT http://localhost:8080/api/v1/registrations/1/status
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "status": "VALIDATED"
}
HTTP *

PUT http://localhost:8080/api/v1/registrations/1/parent-update
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "notes": "Mise a jour parent"
}
HTTP *

GET http://localhost:8080/api/v1/registrations/family/1
Authorization: Bearer {{admin_token}}
HTTP *

# ==============================================================================
# 5. PLANNING ET PRESENCES PREVISIONNELLES (2 endpoints)
# ==============================================================================
GET http://localhost:8080/api/v1/plannings/registration/1
Authorization: Bearer {{admin_token}}
HTTP *

POST http://localhost:8080/api/v1/plannings/registration/1
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "sessions": []
}
HTTP *

# ==============================================================================
# 6. DASHBOARD & STATISTIQUES (1 endpoint)
# ==============================================================================
GET http://localhost:8080/api/v1/dashboard/stats
Authorization: Bearer {{admin_token}}
HTTP *

# ==============================================================================
# 7. COTISATIONS & REGLEMENTS (4 endpoints)
# ==============================================================================
POST http://localhost:8080/api/v1/subscriptions
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "memberId": 1,
  "amount": 50.0
}
HTTP *

POST http://localhost:8080/api/v1/subscriptions/payments
Authorization: Bearer {{admin_token}}
Content-Type: application/json
{
  "subscriptionId": 1,
  "amount": 50.0
}
HTTP *

GET http://localhost:8080/api/v1/subscriptions/1/payments
Authorization: Bearer {{admin_token}}
HTTP *

GET http://localhost:8080/api/v1/subscriptions/member/1
Authorization: Bearer {{admin_token}}
HTTP *
'@ | Set-Content -Path .\audit-41-endpoints.hurl -Encoding utf8

hurl --very-verbose .\health4.hurl