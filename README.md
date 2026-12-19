# E-Bookstore Platform - Spring Boot Backend

An AI-augmented enterprise backend for an E-Commerce platform to view, browse, and purchase books built according to the AI Specialist Cloud FullStack Capstone requirements.

---

## 🌟 Key Features & Customer Journeys

1. **Authentication & User Profiles (`/api/auth`)**
   - User registration with welcome bonus loyalty gift points.
   - User login returning HMAC-SHA256 bearer tokens.
   - Profile endpoint (`/api/auth/me`) tracking current gift points balance.

2. **Catalogue & Discovery (`/api/categories`, `/api/brands`, `/api/products`)**
   - Browse book categories (Fiction, Science & Tech, Business, History, Philosophy, Self-Help).
   - Browse brands / publishers (O'Reilly, Penguin Random House, HarperCollins, MIT Press, etc.).
   - Search & filter catalogue by category, brand, keywords (title, author, description), stock availability, and pagination.
   - Product details tagged with **tentative estimated delivery dates**.
   - Related products discovery by category.
   - **Order-history based smart recommendations**: suggests books from categories the customer previously purchased.

3. **Shopping Cart (`/api/cart`)**
   - Add books to basket, update quantities, remove items, clear cart.
   - Real-time stock validation and subtotal computation.

4. **Address Management (`/api/addresses`)**
   - Store and manage multiple delivery addresses.

5. **Checkout & Payment (`/api/orders`)**
   - Checkout cart items to a pending order with delivery address.
   - **Redeem gift points** during checkout for instant discounts.
   - Flexible payment processing: Credit Card, Debit Card, or Gift Points.
   - Automatic loyalty point accrual on paid purchases.
   - Payment confirmation message and status updates.

6. **Order History, Buy In Again & 48-Hour Cancellation (`/api/orders`)**
   - View complete order history with live order status (`PENDING_PAYMENT`, `PAID`, `CANCELLED`).
   - **"Buy In Again"** feature: quickly add items from a previous order back to the basket.
   - **Cancel Order within 48 hours**: restores stock inventory and refunds redeemed gift points.

---

## 🛠️ Technology Stack

- **Language / Framework:** Java 17, Spring Boot 3.2.5
- **Persistence & ORM:** Spring Data JPA, Hibernate
- **Database:** PostgreSQL (production / local) & H2 (in-memory test / fallback)
- **Security:** HMAC-SHA256 Token Service, BCrypt Password Encoder, Spring Interceptors
- **Documentation:** OpenAPI 3.0 & Swagger UI via Springdoc (`springdoc-openapi-starter-webmvc-ui`)
- **Testing:** JUnit 5, Mockito, Spring Boot Test, MockMvc

---

## 📖 API Endpoints Summary

| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `POST` | `/api/auth/register` | Register new account + bonus gift points | No |
| `POST` | `/api/auth/login` | Login and receive bearer token | No |
| `GET` | `/api/auth/me` | Get authenticated user info & points balance | Yes |
| `GET` | `/api/categories` | List all book categories | No |
| `GET` | `/api/brands` | List all publishers/brands | No |
| `GET` | `/api/products` | Filter & search books (paginated) | No |
| `GET` | `/api/products/{id}` | Book details with estimated delivery | No |
| `GET` | `/api/products/{id}/related` | Books in the same category | No |
| `GET` | `/api/products/recommendations` | Personalized/popular recommendations | Optional |
| `GET` | `/api/cart` | Get current user's shopping cart | Yes |
| `POST` | `/api/cart` | Add/update item in cart | Yes |
| `PUT` | `/api/cart/items/{productId}` | Update item quantity in cart | Yes |
| `DELETE` | `/api/cart/items/{productId}` | Remove item from cart | Yes |
| `DELETE` | `/api/cart` | Clear entire shopping cart | Yes |
| `GET` | `/api/addresses` | List saved delivery addresses | Yes |
| `POST` | `/api/addresses` | Add new delivery address | Yes |
| `GET` | `/api/addresses/{id}` | Get specific delivery address | Yes |
| `DELETE` | `/api/addresses/{id}` | Delete delivery address | Yes |
| `POST` | `/api/orders/checkout` | Create order from cart with address & points | Yes |
| `POST` | `/api/orders/{id}/pay` | Submit payment (Card or Points) | Yes |
| `GET` | `/api/orders` | View user's order history | Yes |
| `GET` | `/api/orders/{id}` | View single order details & cancellability | Yes |
| `POST` | `/api/orders/{id}/cancel` | Cancel order within 48h (restores stock/points)| Yes |
| `POST` | `/api/orders/{id}/buy-again` | Add previous order's items back to cart | Yes |
| `GET` | `/api/orders/buy-again-items` | Get list of previously purchased books | Yes |

---

## 🚀 Getting Started

### 1. Database Configuration
By default, the application connects to PostgreSQL on `localhost:5432/ebookstore`. You can customize the credentials in [`src/main/resources/application.properties`](src/main/resources/application.properties:1) or through environment variables:
```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ebookstore
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=postgres
```

### 2. Build and Run
```bash
# Build the application
mvn clean install

# Run the Spring Boot application
mvn spring-boot:run
```

### 3. Interactive Swagger UI & OpenAPI Docs
Once the application is running, navigate to:
- **Swagger UI:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI JSON Spec:** [http://localhost:8080/api-docs](http://localhost:8080/api-docs)

### 4. Default Seed Data
On startup, [`DataInitializer`](src/main/java/com/ebookstore/config/DataInitializer.java:1) automatically seeds:
- 6 Categories & 6 Brands
- 16 Popular Books with stock, descriptions, and delivery lead times
- Demo user: `demo@ebookstore.com` (password: `password123`) with initial points and sample order history.

---

## 🧪 Testing

Run automated unit and integration test suites:
```bash
mvn test
```
