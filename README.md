<div align="center">

# 🎬 CinePulse

### Next-Gen Full-Stack Movie Ticket Booking & Reservation Platform

[![Java](https://img.shields.io/badge/Java-21-orange.svg?style=for-the-badge&logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x%20%2F%204.x-6DB33F.svg?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1.svg?style=for-the-badge&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Render](https://img.shields.io/badge/Render-Deployed-46E3B7.svg?style=for-the-badge&logo=render&logoColor=white)](https://render.com/)
[![Docker](https://img.shields.io/badge/Docker-Ready-2496ED.svg?style=for-the-badge&logo=docker&logoColor=white)](https://www.docker.com/)

<p align="center">
  Experience cinema reservations reimagined: zero-conflict live seat allocation, dual-mode authentication (OAuth2 & JWT), seamless Razorpay checkout, and automated dynamic PDF e-ticket generation with QR access.
</p>

</div>

---

## 📌 Table of Contents

- [Overview](#-overview)
- [Key Features](#-key-features)
- [Architecture & Tech Stack](#-architecture--tech-stack)
- [Database Schema & ER Highlights](#-database-schema--er-highlights)
- [Installation & Local Setup](#-installation--local-setup)
- [Environment Variables](#-environment-variables)
- [Docker & Cloud Deployment](#-docker--cloud-deployment)
- [API Reference](#-api-reference)
- [Security Model](#-security-model)

---

## 🚀 Overview

**CinePulse** is an enterprise-grade movie ticketing platform developed using Spring Boot and JPA/Hibernate, paired with a modern, glassmorphic UI. Engineered with concurrency safety in mind, it guarantees ACID compliance during peak traffic surges using relational database constraints, dynamic seat state locks, and verified payment webhooks.

---

## ✨ Key Features

- **Seat Locking & Concurrency Protection**: High-fidelity seat layouts with isolated state management (`AVAILABLE`, `LOCKED`, `BOOKED`) preventing double-booking anomalies.
- **Dual Authentication**:
  - **Google OAuth2** single sign-on with role mapping.
  - **Stateless JWT** (JSON Web Tokens) with cryptographically signed bearer credentials.
- **Payment Gateway Integration**: End-to-end checkout flow powered by the **Razorpay Orders & Verification API**, including cryptographic signature verification (`HMAC-SHA256`).
- **Dynamic Digital Passes**: Automated digital ticket generation containing metadata, encrypted verification codes, and dynamic QR barcodes.
- **Responsive Interface**: Pure vanilla CSS/JS single-page frontend served natively via Spring Boot static handlers, eliminating CORS overhead.
- **Containerized Architecture**: Multi-stage Dockerized build for minimal production images on platforms like Render and Railway.

---

## 🛠️ Architecture & Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend Framework** | Spring Boot, Spring MVC, Spring Data JPA, Spring Security |
| **Database & ORM** | MySQL 8.0, Hibernate ORM, HikariCP |
| **Authentication** | Spring Security OAuth2 Client, JJWT (io.jsonwebtoken) |
| **Payments** | Razorpay Java SDK (`com.razorpay:razorpay-java`) |
| **Frontend** | Vanilla JavaScript (ES6+), Modern HTML5, Responsive CSS3 |
| **DevOps & Hosting** | Docker, Render Web Services, Aiven Cloud MySQL |

---

## 🗄️ Database Schema & ER Highlights

- **`users`**: Manages credential hashes, profile data, roles (`USER`, `ADMIN`), and OAuth identities.
- **`movies`**: Titles, genres, certificates, duration, poster URLs, and spotlight details.
- **`theatres` & `screens`**: Multiplex definitions with tiered seating layouts.
- **`shows`**: Linkage between screen, movie, runtime schedule, and base price tiers.
- **`seats` & `show_seats`**: Unique relational index tracking individual seat positions across dynamic show runs with nullable booking foreign keys.
- **`bookings` & `payments`**: Comprehensive transactional records detailing Razorpay order IDs, payment signatures, and booking statuses.

---

## ⚙️ Installation & Local Setup

### Prerequisites
- **JDK 21** or later installed.
- **MySQL Server 8.0+** running locally.
- **Maven 3.9+** (or use the included `./mvnw` wrapper).

### 1. Clone the Repository
```bash
git clone https://github.com/h4rshgithub/CinePulse.git
cd CinePulse
```

### 2. Configure Local Database
Open MySQL Workbench or your CLI and execute:
```sql
CREATE DATABASE bms_db;
```

### 3. Set Local Environment Variables
Configure your run configuration or terminal session with the following variables:
```bash
export GOOGLE_CLIENT_ID="your-client-id.apps.googleusercontent.com"
export GOOGLE_CLIENT_SECRET="your-client-secret"
export RAZORPAY_KEY_ID="rzp_test_xxxx"
export RAZORPAY_KEY_SECRET="your-razorpay-secret"
```

### 4. Build and Run
```bash
./mvnw clean spring-boot:run
```
Visit `http://localhost:8080` in your browser.

---

## 🔐 Environment Variables

The application relies on environment variables for external configurations:

| Key | Description | Production Example |
| :--- | :--- | :--- |
| `PORT` | Web server listening port | `10000` (Render Default) |
| `SPRING_DATASOURCE_URL` | JDBC Connection String | `jdbc:mysql://<host>:<port>/<db>?sslMode=REQUIRED` |
| `SPRING_DATASOURCE_USERNAME` | Database username | `avnadmin` |
| `SPRING_DATASOURCE_PASSWORD` | Database password | `your_db_password` |
| `GOOGLE_CLIENT_ID` | OAuth2 Google Web Client ID | `146444...apps.googleusercontent.com` |
| `GOOGLE_CLIENT_SECRET` | OAuth2 Client Secret | `GOCSPX-...` |
| `RAZORPAY_KEY_ID` | Razorpay Merchant Key ID | `rzp_test_...` / `rzp_live_...` |
| `RAZORPAY_KEY_SECRET` | Razorpay Key Secret | `NEQxKu...` |
| `JWT_SECRET` | Minimum 256-bit hexadecimal key | `404E635266556A586E32...` |

---

## 🐳 Docker & Cloud Deployment

### Docker Multi-Stage Build
A production-optimized `Dockerfile` is included in the project root:

```dockerfile
# Build Stage
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Runtime Stage
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Deploying to Render
1. Create a **New Web Service** pointing to `h4rshgithub/CinePulse`.
2. Choose **Docker** as the runtime.
3. Attach your cloud MySQL instance (e.g., Aiven) by filling the **Environment Variables** in the service dashboard.
4. Update the **Authorized redirect URIs** in your Google Cloud Console to match the production domain:
   ```text
   https://<your-render-subdomain>.onrender.com/login/oauth2/code/google
   ```

---

## 📡 API Reference

### Authentication
- `POST /api/auth/register` - Create an account
- `POST /api/auth/login` - Authenticate via email/password & receive JWT
- `GET /login/oauth2/code/google` - OAuth2 callback

### Movies & Shows
- `GET /api/movies` - Retrieve all available movies
- `GET /api/movies/{id}` - Fetch specific movie details
- `GET /api/shows/movie/{movieId}` - Fetch cinema showtimes
- `GET /api/shows/{id}/seats` - Live visual seat layout and booking states

### Booking & Checkout
- `POST /api/bookings/initiate` - Lock seats and initialize Razorpay order
- `POST /api/bookings/verify-payment` - Cryptographically verify payment & confirm ticket
- `GET /api/bookings/{id}/ticket` - Download generated ticket pass

---

## 🔒 Security Model

- **Authentication Statelessness**: Secure session handshakes convert OAuth2 or standard authentication into an encrypted JWT token stored in browser local storage.
- **Credential Segregation**: Zero secrets or credentials committed to Git history; all protected endpoints validate JWT tokens via `JwtAuthenticationFilter`.
- **Payment Verification Integrity**: Prevents client-side balance spoofing by verifying signature validation strictly on the server:
  $$\text{HMAC\_SHA256}(\text{order\_id} + "|" + \text{payment\_id}, \text{secret})$$

---

<div align="center">
  <sub>Engineered with ❤️ by Harsh Singh. Built for performance, security, and moviegoers everywhere.</sub>
</div>
