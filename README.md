# SupportDesk Lite

Une API REST de gestion de tickets de support, développée avec Java 21 et Spring Boot. J'ai fait ce projet pour pratiquer des sujets backend qui m'intéressaient : authentification JWT, contrôle d'accès par rôle, migrations de base de données et gestion de workflow.

## Contexte

L'idée c'est de remplacer les spreadsheets ou les fils de chat pour suivre les demandes de support. L'API permet de créer des tickets, de les assigner à des agents et de suivre leur statut, avec un historique de chaque changement.

## Fonctionnalités

- Authentification JWT avec inscription et connexion.
- Contrôle d'accès par rôle : `ADMIN`, `AGENT`, `CUSTOMER`.
- Endpoint admin pour créer des comptes staff.
- CRUD de tickets avec statut, priorité, rapporteur et agent assigné.
- Flow de réclamation de tickets non assignés par les agents.
- Validation des transitions de statut.
- Commentaires publics et notes internes staff.
- Calcul de la date d'échéance SLA selon la priorité.
- Métriques dashboard par statut, priorité, tickets en retard et temps de résolution moyen.
- Schéma PostgreSQL géré par Flyway.
- Documentation Swagger/OpenAPI.
- Docker Compose pour le développement local.
- CI GitHub Actions.

## Stack technique

- Java 21
- Spring Boot 3.5
- Spring Security
- Spring Data JPA / Hibernate
- PostgreSQL
- Flyway
- JUnit, Spring Security Test et Testcontainers
- Docker
- GitHub Actions

## Lancer avec Docker

```bash
docker compose up --build
```

L'API sera disponible sur :

- API : `http://localhost:8080`
- Swagger UI : `http://localhost:8080/swagger-ui.html`
- Health check : `http://localhost:8080/actuator/health`

Identifiants admin par défaut (depuis `docker-compose.yml`) :

- Email : `admin@supportdesk.dev`
- Mot de passe : `admin12345`

## Lancer le frontend séparé

```bash
cd frontend
npm install
npm run dev
```

L'appli React tourne sur `http://localhost:5173` et proxifie les appels API vers `http://localhost:8080`.

## Lancer les tests

```bash
mvn verify
```

Les tests d'intégration utilisent Testcontainers, Docker doit donc être lancé.

## Principaux endpoints

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `GET /api/v1/users/me`
- `POST /api/v1/admin/users`
- `GET /api/v1/tickets`
- `POST /api/v1/tickets`
- `GET /api/v1/tickets/{ticketId}`
- `PUT /api/v1/tickets/{ticketId}`
- `PATCH /api/v1/tickets/{ticketId}/assign`
- `PATCH /api/v1/tickets/{ticketId}/claim`
- `PATCH /api/v1/tickets/{ticketId}/status`
- `POST /api/v1/tickets/{ticketId}/comments`
- `GET /api/v1/dashboard/metrics`

## Documentation

- Notes d'architecture : [`docs/architecture.md`](docs/architecture.md)
- Exemples d'appels API : [`docs/api-examples.md`](docs/api-examples.md)

## Notes techniques

- L'auth JWT est stateless : le filtre reconstruit le contexte de sécurité à partir du token à chaque requête.
- Flyway gère tout le schéma, Hibernate fait juste une validation au démarrage — ça évite les décalages entre les entités et la base.
- La visibilité des tickets dépend du rôle : un client ne voit que les siens, un agent voit les non-assignés ou les siens, l'admin voit tout.
- Les transitions de statut sont validées — on ne peut pas passer directement de CLOSED à OPEN par exemple.
- Les notes internes sont filtrées côté service pour les clients.
- Testcontainers lance un vrai PostgreSQL pendant les tests, ce qui est plus fiable que H2.

## Améliorations possibles

- Notifications par email quand un ticket est assigné.
- Export CSV pour les admins.
- Rate limiting sur les endpoints d'authentification.
- Recherche plein texte avec PostgreSQL `tsvector`.
- Manifests de déploiement pour l'API et le frontend.

## Licence

MIT
