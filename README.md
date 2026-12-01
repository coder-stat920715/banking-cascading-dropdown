# BankWise — Country/State Cascading Dropdown

Full-stack demo: React 19 + Vite + Axios, Java 21 + Spring Boot 3.5 + Spring Data JPA, PostgreSQL 16.

## Run
1. Start PostgreSQL: `docker compose up -d` (from project root).
2. Backend: `cd backend && mvn spring-boot:run`
3. Frontend: `cd frontend && npm install && npm run dev`
4. Open http://localhost:5173

Backend runs at http://localhost:8080.

## APIs
- `GET /api/v1/countries`
- `GET /api/v1/countries/{countryCode}/states`
- `POST /api/v1/customer-addresses`

Example POST:
```json
{
  "customerName": "Aarav Sharma",
  "countryCode": "IN",
  "stateCode": "WB",
  "city": "Kolkata",
  "postalCode": "700001"
}
```

## Design
`COUNTRY (1) -> STATE (many)`. React loads countries once, then loads states only when the country changes. It clears the state selection immediately and aborts stale requests. The backend independently validates that the selected state belongs to the selected country.

Seed data includes India, USA, UK, Canada and Australia. Demo credentials are in `application.yml`; replace them with environment-based secrets for real use.
