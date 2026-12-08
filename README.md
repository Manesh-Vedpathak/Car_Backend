# Car Rental Management System — Spring Boot Backend

Backend API for the React application running at `http://localhost:3000`.

## Requirements
- JDK 21+
- Maven 3.9+
- MySQL 8+

## Run locally
1. Create database (or allow Hibernate to create it):
   `CREATE DATABASE car_rental_db;`
2. Update `src/main/resources/application.properties` or set environment variables:
   - `DB_URL=jdbc:mysql://localhost:3306/car_rental_db?createDatabaseIfNotExist=true`
   - `DB_USERNAME=root`
   - `DB_PASSWORD=your_mysql_password`
   - `JWT_SECRET=replace-with-a-long-random-secret-at-least-32-characters`
   - `FRONTEND_URL=http://localhost:3000`
3. Run: `mvn spring-boot:run`

Default admin account (change before real deployment):
- Email: `admin@carrental.com`
- Password: `Admin@123`

You can override these using `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME`.

## Main API routes
### Public
- `POST /api/auth/register` — `{ "name":"...", "email":"...", "password":"...", "mobile":"..." }`
- `POST /api/auth/login` — `{ "email":"...", "password":"..." }`
- `GET /api/cars`
- `GET /api/cars/{id}`

### Authenticated customer
- `GET /api/auth/me`
- `GET /api/profile`, `PUT /api/profile`
- `POST /api/bookings` — `{ "carId":1, "fromDate":"2026-12-10", "toDate":"2026-12-13", "paymentMethod":"CASH" }`
- `GET /api/bookings/my`
- `PATCH /api/bookings/{id}/payment?value=PAID` (demo/manual only)

### Admin (ROLE_ADMIN)
- `GET /api/admin/dashboard`
- `GET /api/admin/cars`, `POST /api/admin/cars`, `PUT /api/admin/cars/{id}`, `DELETE /api/admin/cars/{id}`
- `GET /api/admin/bookings`
- `PATCH /api/admin/bookings/{id}/status?value=APPROVED` or `REJECTED`
- `GET /api/admin/reports/bookings?from=2026-12-01&to=2026-12-31`
- `GET /api/admin/reports/pdf?from=2026-12-01&to=2026-12-31`

## Important implementation notes
- Passwords are stored using BCrypt; JWT is required for protected endpoints.
- Rental days are calculated as the number of nights/days between pickup and return dates. A three-day rental uses a pickup date and a return date three days later.
- Pending and approved bookings block overlapping dates to avoid double booking.
- Car image URLs are stored in `imageUrl`. Upload images to Cloudinary from the frontend or add a signed server-side upload integration before production.
- Online payment is NOT considered secure just because the browser sends `PAID`. The included payment status endpoint is for local integration/testing only. For production, integrate Razorpay/another gateway and verify signed server callbacks/webhooks before marking a payment as paid.
- Reports currently export booking rows as PDF. Add page-break handling for very large reports before production.
- Set `spring.jpa.hibernate.ddl-auto=validate` and use Flyway/Liquibase migrations for production.
