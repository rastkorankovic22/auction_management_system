# Auction Management System

Full-stack auction management application built with **Java (Spring Boot)**, **PostgreSQL**, and **Angular** (standalone components), covering role-based administration (`ADMIN` and `ORGANIZER`), lot management, bidding, and basic statistics.

## Overview

The application supports two main roles with JWT-based authentication and role-based access control:

- **ADMIN**
  - Manage user accounts (create organizers, activate/deactivate accounts, view users).
  - Create, update, schedule, and cancel auctions, and reassign organizers while auctions are in `DRAFT` or `ACTIVE` status (edits are blocked on `CLOSED` and `CANCELLED` auctions).
  - View auctions across all statuses and organizers, filter/inspect full auction details, lots, and bid history, and monitor platform-wide and per-organizer performance statistics (closed auctions, sold/unsold lots, total revenue).
- **ORGANIZER**
  - View assigned auctions and manage lots (`OPEN`, `SOLD`, `UNSOLD`).
  - Edit existing lots while the parent auction is in `DRAFT` status.
  - Transition auction lifecycle states (`DRAFT` -> `ACTIVE` -> `CLOSED` / `CANCELLED`) according to business rules.
  - Record and track bids on open lots and automatically update lot pricing and status when closing auctions.

## Tech Stack

- **Backend:** Java, Spring Boot, Spring Security (JWT), Spring Data JPA / Hibernate, Bean Validation, Maven
- **Database:** PostgreSQL
- **Frontend:** Angular (Standalone Components, Forms, Guards & HTTP Interceptors, Dark Mode UI)

## Project Structure

auction_management_system/
├── backend/          # Spring Boot REST API
├── frontend/         # Angular application
├── .gitignore
└── README.md

## Prerequisites

- **Java** (17 or 21) and **Maven**
- **Node.js** (LTS) and **Angular CLI**
- **PostgreSQL** (running locally or via Docker)

## Configuration & Running Locally

### 1. PostgreSQL Database

Create a PostgreSQL database (for example `auction_management_system`):

CREATE DATABASE auction_management_system;

Database connection settings, JWT secret, and initial admin credentials are configured in `backend/src/main/resources/application.properties` and can be overridden via environment variables:

spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/auction_management_system}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD:1234}

app.jwt.secret=${JWT_SECRET:auction-management-system-dev-secret-key}
app.jwt.expiration-ms=86400000

app.admin.full-name=System Admin
app.admin.email=${ADMIN_EMAIL:admin1234@gmail.com}
app.admin.password=${ADMIN_PASSWORD:admin1234}

### 2. Backend (Spring Boot)

From the `backend` directory:

./mvnw spring-boot:run

*(Or `mvn spring-boot:run` if Maven is installed globally.)*

The API starts on `http://localhost:8080`.

### 3. Frontend (Angular)

From the `frontend` directory, install dependencies and start the dev server:

npm install
ng serve

Open `http://localhost:4200` in your browser.

## Main Routes & Workflows

- `/login` — Sign in with JWT authentication and redirect by role.
- `/admin/users` — Manage organizer accounts and account status.
- `/admin/auctions` & `/admin/auctions/:id` — Oversee auctions, filter by status/organizer, inspect lots and bids, and review statistics.
- `/organizer/auctions` & `/organizer/auctions/:id` — Manage assigned auctions, draft lots, lifecycle transitions, and bids.

## Default Admin Account

On first startup, the application automatically seeds a default admin user (via `AdminSeeder`) using values from `application.properties`:

- **Email:** `admin1234@gmail.com`
- **Password:** `admin1234`

## Notes

- Default values in `application.properties` are intended for local development only; use environment variables when deploying or sharing credentials.
