# 📚 BookWorm — E-Bookstore Enterprise Platform

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://www.oracle.com/java/)
[![OpenAPI](https://img.shields.io/badge/OpenAPI-3.0-blue.svg)](https://swagger.io/specification/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)

An enterprise-grade, full-stack E-Commerce bookstore platform built as part of the **AI Specialist Cloud FullStack Capstone Project** utilizing Agentic AI workflows with **IBM Bob**.

---

## 📋 Table of Contents
- [Project Overview](#-project-overview)
- [System Architecture](#-system-architecture)
- [Key Features & Capstone User Journeys](#-key-features--capstone-user-journeys)
- [Technology Stack](#-technology-stack)
- [API Reference](#-api-reference)
- [Loyalty Points & Pricing (INR ₹)](#-loyalty-points--pricing-inr-)
- [Quick Start & Running Locally](#-quick-start--running-locally)
- [Interactive Web UI](#-interactive-web-ui)
- [Automated Testing](#-automated-testing)
- [Pre-Seeded Demo Data](#-pre-seeded-demo-data)
- [Project Structure](#-project-structure)

---

## 🎯 Project Overview

This capstone project delivers a modern backend solution for an online bookstore where customers can view, search, filter, and purchase books with advanced e-commerce capabilities including:
- **Intelligent Order-History Recommendations**
- **Dynamic Delivery Lead Times & Tentative Arrival Dates**
- **Loyalty Gift Points Accrual & Instant Cart Discounts**
- **"Buy In Again" One-Click Reordering**
- **48-Hour Order Cancellation & Automatic Stock/Points Restoration**

---

## 🏗️ System Architecture

```
+-------------------------------------------------------------------------+
|                       Client Layer (Web UI / SPA)                       |
|               HTML5 / CSS3 / JavaScript (Indian Rupee INR ₹)            |
+-------------------------------------------------------------------------+
                                    │
                                    ▼ HTTP (REST JSON / Bearer Auth)
+-------------------------------------------------------------------------+
|                    Spring Boot 3.2.5 REST Layer                         |
|  AuthController | ProductController | CartController | OrderController  |
+-------------------------------------------------------------------------+
                                    │
                                    ▼
+-------------------------------------------------------------------------+
|                        Business Service Layer                           |
|   AuthService   | CatalogueService  |   CartService  |   OrderService   |
|   (Token/BCrypt)|  (Specs/LeadTimes)| (Stock Checks) |  (Points/Cancel) |
+-------------------------------------------------------------------------+
                                    │
                                    ▼
+-------------------------------------------------------------------------+
|                  Data Access Layer (Spring Data JPA)                    |
|   UserRepository| ProductRepository | CartRepository | OrderRepository  |
+-------------------------------------------------------------------------+
                                    │
                                    ▼
+-------------------------------------------------------------------------+
|                            Database Layer                               |
|                  PostgreSQL 15+ / In-Memory H2 DB                       |
+-------------------------------------------------------------------------+
```

---

## 🌟 Key Features & Capstone User Journeys

| # | User Journey | Technical Implementation |
|---|---|---|
| 1 | **User Registration & Login** | BCrypt password hashing, signed HMAC-SHA256 Bearer tokens, 350 welcome bonus gift points. |
| 2 | **Category Selection** | Filter catalogue across Fiction, Science & Tech, Business, History, Philosophy, Self-Help. |
| 3 | **Publisher / Brand Filtering** | Browse books by publisher (O'Reilly, Penguin Random House, HarperCollins, MIT Press, etc.). |
| 4 | **Product Catalogue & Search** | Full-text keyword search across titles, authors, descriptions, and stock availability. |
| 5 | **Tentative Delivery Date** | Real-time computation of arrival dates derived from product shipping lead times (`deliveryDays`). |
| 6 | **Related Products** | Automatic shelf discovery of books in the same category excluding the active product. |
| 7 | **Shopping Basket Management** | Add books, adjust quantities, stock threshold validation, and real-time subtotal calculation. |
| 8 | **Order History & Status** | Live order tracking (`PENDING_PAYMENT`, `PAID`, `CANCELLED`) with cancellation eligibility. |
| 9 | **Smart Recommendations** | Recommends books based on the user's past purchase categories, backfilled with top titles. |
| 10 | **Delivery Address Selection** | Manage and select shipping addresses across Indian cities (Bengaluru, Mumbai, etc.). |
| 11 | **Payment & Points Redemption** | Instant rupee discount using loyalty gift points (1 pt = ₹1.00) and multi-option payment. |
| 12 | **"Buy In Again" & 48h Cancellation** | Reload previous order items into basket in one click; cancel order within 48 hours with full refund. |

---

## 🛠️ Technology Stack

- **Backend:** Java 17, Spring Boot 3.2.5
- **ORM & Data:** Spring Data JPA, Hibernate ORM
- **Database:** PostgreSQL (production / local) & H2 (embedded testing)
- **Security:** HMAC-SHA256 Token Service, BCrypt Password Encoder, Spring Interceptors
- **API Documentation:** SpringDoc OpenAPI 3.0 & Swagger UI
- **Testing:** JUnit 5, Mockito, Spring Boot Test, MockMvc
- **Frontend / Demo:** Modern Responsive SPA (`index.html`) with PowerShell HTTP Server (`server.ps1`)

---

## 📖 API Reference

### 🔐 Authentication (`/api/auth`)
| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `POST` | `/api/auth/register` | Register new user account + welcome gift points | No |
| `POST` | `/api/auth/login` | Authenticate user & return Bearer token | No |
| `GET` | `/api/auth/me` | Fetch authenticated user profile & points balance | Yes |

### 📚 Catalogue & Products (`/api/products`, `/api/categories`, `/api/brands`)
| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `GET` | `/api/categories` | List all book categories | No |
| `GET` | `/api/brands` | List all publishers/brands | No |
| `GET` | `/api/products` | Search & filter books (category, brand, keyword, inStock) | No |
| `GET` | `/api/products/{id}` | Book details with tentative estimated delivery | No |
| `GET` | `/api/products/{id}/related` | Books in the same category | No |
| `GET` | `/api/products/recommendations` | Smart recommendations based on order history | Optional |

### 🛒 Shopping Basket (`/api/cart`)
| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `GET` | `/api/cart` | Get current user's shopping basket | Yes |
| `POST` | `/api/cart` | Add book to basket / increment quantity | Yes |
| `PUT` | `/api/cart/items/{productId}` | Update exact item quantity | Yes |
| `DELETE` | `/api/cart/items/{productId}` | Remove specific book from basket | Yes |
| `DELETE` | `/api/cart` | Clear entire shopping basket | Yes |

### 📍 Delivery Addresses (`/api/addresses`)
| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `GET` | `/api/addresses` | List all user delivery addresses | Yes |
| `POST` | `/api/addresses` | Add a new delivery address | Yes |
| `GET` | `/api/addresses/{id}` | Get delivery address details | Yes |
| `DELETE` | `/api/addresses/{id}` | Delete a delivery address | Yes |

### 📦 Orders, Checkout & Cancellation (`/api/orders`)
| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `POST` | `/api/orders/checkout` | Create pending order with address & gift points discount | Yes |
| `POST` | `/api/orders/{id}/pay` | Submit payment (UPI, Cards, Points) & earn loyalty points | Yes |
| `GET` | `/api/orders` | View user order history with `cancellable` flag | Yes |
| `GET` | `/api/orders/{id}` | Get detailed order status and items | Yes |
| `POST` | `/api/orders/{id}/cancel` | Cancel order within 48h (refunds points & restores stock)| Yes |
| `POST` | `/api/orders/{id}/buy-again` | "Buy In Again": Reload previous order items into basket | Yes |
| `GET` | `/api/orders/buy-again-items` | List of previously purchased books | Yes |

---

## 💰 Loyalty Points & Pricing (INR ₹)

- **Currency:** Indian Rupee (`₹` / INR) across all products, orders, and UI components.
- **Points Redemption:** **1 Gift Point = ₹1.00 instant discount** during checkout.
- **Points Accrual:** **5% points back** on every paid purchase (e.g., an order of ₹1,499 earns +75 Gift Points).

---

## 🚀 Quick Start & Running Locally

### 1. Prerequisites
- Java 17+ JDK
- Maven 3.8+
- PostgreSQL (optional; in-memory H2 runs automatically if PostgreSQL is unavailable)

### 2. Configure Database
Settings can be adjusted in [`src/main/resources/application.properties`](src/main/resources/application.properties:1) or via environment variables:
```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ebookstore
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=postgres
```

### 3. Build & Run
```powershell
# Build application package
mvn clean install

# Start Spring Boot backend
mvn spring-boot:run
```

### 4. Access Interactive API Documentation
- **Swagger UI:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI 3.0 JSON:** [http://localhost:8080/api-docs](http://localhost:8080/api-docs)

---

## 💻 Interactive Web UI

The project includes an interactive web client served directly in the browser:

👉 **Local Web App:** [http://localhost:3000/](http://localhost:3000/)

To launch the local web server manually:
```powershell
powershell.exe -ExecutionPolicy Bypass -File .\server.ps1 -Port 3000
```

---

## 🧪 Automated Testing

Exhaustive unit and integration test suites are included:
```powershell
# Run all automated test suites
mvn test
```

### Test Coverage Highlights:
- [`AuthServiceTest`](src/test/java/com/ebookstore/service/AuthServiceTest.java:1): Registration, token verification, duplicate email conflict handling.
- [`CatalogueServiceTest`](src/test/java/com/ebookstore/service/CatalogueServiceTest.java:1): Filter specifications, keyword search, recommendation algorithms.
- [`CartServiceTest`](src/test/java/com/ebookstore/service/CartServiceTest.java:1): Stock boundary checks and quantity management.
- [`OrderServiceTest`](src/test/java/com/ebookstore/service/OrderServiceTest.java:1): Points redemption math, 48-hour cancellation, stock/points refund logic.
- [`EbookstoreIntegrationTest`](src/test/java/com/ebookstore/EbookstoreIntegrationTest.java:1): Full MockMvc end-to-end journey (Auth -> Browse -> Cart -> Checkout -> Pay -> Buy Again -> Cancel).

---

## 👤 Pre-Seeded Demo Data

On initial startup, [`DataInitializer`](src/main/java/com/ebookstore/config/DataInitializer.java:1) seeds:
- **6 Categories & 6 Publishers**
- **16 Books** with prices in INR (₹), stock inventory, and lead times
- **Demo User:**
  - **Email:** `user@ebookstore.com`
  - **Password:** `password123`
  - **Gift Points:** 350 Points (₹350 discount value)
  - **Order History:** 1 completed order (Designing Data-Intensive Applications) to immediately demonstrate the recommendation engine and "Buy In Again" features.

---

## 📂 Project Structure

```
ebookstore/
├── src/
│   ├── main/
│   │   ├── java/com/ebookstore/
│   │   │   ├── config/          # BeanConfig, DataInitializer, OpenApiConfig, WebConfig
│   │   │   ├── controller/      # Auth, Catalogue, Cart, Address, Order REST Controllers
│   │   │   ├── dto/             # Strongly typed DTO Records
│   │   │   ├── exception/       # ApiException, GlobalExceptionHandler
│   │   │   ├── model/           # User, Product, Category, Brand, CartItem, Address, Order
│   │   │   ├── repository/      # Spring Data Repositories with custom JPQL queries
│   │   │   ├── security/        # AuthInterceptor, TokenService (HMAC-SHA256)
│   │   │   └── service/         # AuthService, CatalogueService, CartService, OrderService
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       ├── java/com/ebookstore/ # Service unit tests & MockMvc integration tests
│       └── resources/
│           └── application.properties
├── index.html                   # Interactive Single Page Web Application (INR ₹)
├── server.ps1                   # Lightweight PowerShell HTTP server
├── DEVELOPMENT_STEPS_EXPLANATION.txt # Capstone video presentation script & POV report
├── pom.xml                      # Maven dependencies and build configuration
└── README.md                    # Project documentation
```
