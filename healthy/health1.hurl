# 1. Connexion avec le compte activé (EXTERNAL_USER, enabled = true)
POST http://localhost:8080/api/v1/auth/login
Content-Type: application/json
{
  "email": "verif.compte@asso.fr",
  "password": "PassAudit2026!"
}

HTTP 200
[Captures]
token: jsonpath "$.token"