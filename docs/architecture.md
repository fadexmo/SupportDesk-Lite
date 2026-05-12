# Architecture

SupportDesk Lite est une API REST pour gérer des tickets de support internes et clients.

## Modules principaux

- `auth` : inscription, connexion et génération du token JWT.
- `security` : configuration Spring Security stateless et vérification du JWT.
- `user` : modèle utilisateur, rôles et création de comptes staff.
- `ticket` : cycle de vie des tickets, commentaires, dates SLA et règles de workflow.
- `dashboard` : métriques opérationnelles sur le scope de tickets visible.
- `exception` : gestion centralisée des erreurs avec réponses JSON cohérentes.

## Rôles

- `CUSTOMER` : crée des tickets, voit uniquement les siens, peut commenter et modifier ses tickets ouverts.
- `AGENT` : voit les tickets non assignés ou assignés à lui, peut les réclamer et changer leur statut.
- `ADMIN` : voit tous les tickets, crée des comptes staff, assigne les tickets et gère le workflow.

## Cycle de vie d'un ticket

Transitions de statut autorisées :

- `OPEN` -> `IN_PROGRESS`, `CLOSED`
- `IN_PROGRESS` -> `OPEN`, `RESOLVED`
- `RESOLVED` -> `IN_PROGRESS`, `CLOSED`
- `CLOSED` -> terminal

Chaque changement de statut est enregistré dans `ticket_status_history`, ce qui donne un historique complet du cycle de vie du ticket.

## Persistance

PostgreSQL est la base de données. Flyway gère la création du schéma via des migrations versionnées. Hibernate tourne avec `ddl-auto=validate`, donc l'app plante au démarrage si les entités et les migrations ne sont plus alignées.

## Sécurité

L'API est stateless. Les clients envoient `Authorization: Bearer <token>` sur les endpoints protégés. Les JWT sont signés HMAC-SHA256 et incluent l'issuer, le subject, l'id utilisateur, le rôle, la date d'émission et l'expiration.
