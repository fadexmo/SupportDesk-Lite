# API Examples

The local API listens on `http://localhost:8080`.

## Login as bootstrap admin

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@supportdesk.dev","password":"admin12345"}'
```

Store the returned token:

```bash
TOKEN="paste-token-here"
```

## Create an agent

```bash
curl -s -X POST http://localhost:8080/api/v1/admin/users \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Nora Agent","email":"agent@supportdesk.dev","password":"agent12345","role":"AGENT"}'
```

## Register a customer

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Camille Customer","email":"customer@example.com","password":"customer12345"}'
```

Store the returned customer token:

```bash
CUSTOMER_TOKEN="paste-customer-token-here"
```

## Create a ticket

```bash
curl -s -X POST http://localhost:8080/api/v1/tickets \
  -H "Authorization: Bearer $CUSTOMER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"Cannot access billing page","description":"The billing page returns a blank screen after login.","priority":"HIGH"}'
```

## Search tickets

```bash
curl -s "http://localhost:8080/api/v1/tickets?status=OPEN&priority=HIGH&q=billing" \
  -H "Authorization: Bearer $TOKEN"
```

## Assign a ticket

```bash
curl -s -X PATCH http://localhost:8080/api/v1/tickets/1/assign \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"agentId":2}'
```

## Add an internal note

```bash
curl -s -X POST http://localhost:8080/api/v1/tickets/1/comments \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"body":"Payment provider timeout in logs.","internalNote":true}'
```

## Dashboard

```bash
curl -s http://localhost:8080/api/v1/dashboard/metrics \
  -H "Authorization: Bearer $TOKEN"
```
