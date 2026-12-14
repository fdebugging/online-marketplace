# Group 3 – Project Roles and Checklist

**Online Marketplace Management System · Due Monday, December 14, 2026 at 11:59 pm**

Each person owns one entity across every project, plus one shared job.

**To tick an item off:** open this file on GitHub, click the pencil icon (Edit), change `- [ ]` to `- [x]` for the items you finished, then click **Commit changes**. Boxes in this file can't be clicked directly.

| Role | Member | Student # | GitHub |
|---|---|---|---|
| 1 – Seller + Eureka + Security | Farzana Happy | 301340971 | FHappy24 |
| 2 – Product | Fatima Dabbous | 301368242 | fdebugging |
| 3 – Customer + Project Setup | Shusant | 301195706 | shusant1 |
| 4 – Order + Business Rules | Fatima Dabbous (taken over from Ildaphonse Cornolius, 300699371) | 301368242 | fdebugging |

> **December 14 update:** the remaining unfinished work was taken over by Fatima Dabbous so the project could be submitted on time: all of Role 4 (Orders), the full group integration testing, merging the Postman tests and the final documentation review. Those items are marked *(Fatima)* below.

---

## Role 1 – Seller + Eureka + Security (Farzana)

**Eureka Server**
- [x] Create the Eureka Server project with `@EnableEurekaServer`
- [x] Register MS1 and MS2 with it
      
**Microservice 1 – Seller**
- [x] Seller entity: ID, seller name, business name, email, phone, business address, registration date, status (Active / Inactive)
- [x] Validation on required fields and `@Email` on email
- [x] `SellerRepository` extending `ReactiveMongoRepository`
- [x] `SellerService` returning `Mono` / `Flux`, with an error when a seller isn't found
- [x] REST controller: GET all, GET by ID, POST, PUT, DELETE, with correct status codes
- [x] Thymeleaf pages: add, list, edit, delete sellers

**Spring Security (in MS1)**
- [x] Form-based login using `SecurityWebFilterChain`
- [x] Roles (ADMIN / SELLER / CUSTOMER) controlling access to pages and endpoints
- [x] Make sure MS2 can still call MS1's REST API (done by Fatima: HTTP Basic)

**Microservice 2 – Seller endpoints**
- [x] `/api/sellers` via WebClient: get all, get by ID, add, update, delete

**React – Seller pages**
- [x] Seller list, seller details, add/edit form, delete button

**Testing and data**
- [x] Unit tests for the Seller service and controller
- [x] Postman requests for every seller endpoint
- [x] Sample sellers in MongoDB
- [ ] One innovation feature (e.g. a seller sales dashboard)

---

## Role 2 – Product (Fatima)

**Project setup (taken over from Role 3)**
- [x] Thymeleaf: shared layout, CSS, and nav menu (Home, Manage Sellers, Manage Products, View Products by Seller, Customer Profiles, Place Orders, Order History)

**Microservice 1 – Product**
- [x] Product entity: ID, name, description, category, price, quantity, image URL (optional), seller ID, status (Available / Out of Stock / Discontinued)
- [x] Validation: required fields, price > 0, quantity ≥ 0
- [x] `ProductRepository` extending `ReactiveMongoRepository`, with `findBySellerId`, `findByNameContainingIgnoreCase`, `findByCategory`
- [x] `ProductService` returning `Mono` / `Flux`, with an error when a product isn't found
- [x] REST controller: GET all, GET by ID, GET by seller, search by name/category, POST, PUT, DELETE
- [x] Thymeleaf pages: add product for a seller, list, view details, edit, delete, products by seller, search by name or category

**Shared job: stock methods for Order**
- [x] `checkStock()` and `decreaseStock()` (plus `increaseStock()`) in `ProductService` for Role 4 to use
- [x] Status switches to Out of Stock when quantity hits 0

**Extra work for the team**
- [x] HTTP Basic in MS1 so MS2 can call the REST API (Role 1 open item)
- [x] Fixed `Ms1ApplicationTests` (wrong package)
- [x] README rewrite and this roles checklist

**Microservice 2 – Product endpoints**
- [x] `/api/products` via WebClient: get all, get by ID, by seller, search, low-stock, add, update, quantity, status, delete (`ProductGatewayController`, `ProductGatewayService`)

**React – Product pages**
- [x] Product list (table) and product details
- [x] Add/edit form and delete button
- [x] Search by name and filter by category
- [x] Products by seller
- [x] Update quantity and status, plus the low-stock alert strip

**Testing and data**
- [x] Unit tests for the Product service and controller (33 tests in MS1) and the MS2 product gateway (12 tests)
- [x] Postman requests for every product endpoint, in MS1 and through MS2 (27 requests, 49 checks – `postman/` folder)
- [x] Sample products in MongoDB
- [x] One innovation feature: low-stock alert

---


## Role 3 – Customer + Project Setup (Shusant)

**Project setup**
- [x] Create the MS2 and React projects and push to the repo
- [x] MS2: WebClient setup using Eureka service discovery and load balancing
- [x] MS1: global error handling with `@RestControllerAdvice` (done by Farzana)
- [x] MS2: error handling when MS1 is down or returns an error
- [x] React: dashboard, navigation, shared Axios client, success/error messages
- [x] React login and logout with authentication forwarding

**Microservice 1 – Customer**
- [x] Customer entity with all required fields
- [x] Required field, email and phone validation
- [x] CustomerRepository extending ReactiveMongoRepository
- [x] Reactive CustomerService using Mono and Flux
- [x] Duplicate email checking
- [x] All five Customer CRUD REST endpoints
- [x] Thymeleaf registration, list, details and editing pages
- [x] Administrator-only customer management

**Microservice 2 – Customer endpoints**
- [x] All five Customer endpoints through WebClient
- [x] Authentication forwarding and HTTP status preservation

**React – Customer pages**
- [x] Customer list, details, registration and editing
- [x] Integration with MS2 and shared Axios client

**Testing and data**
- [x] Customer service tests (11 passed)
- [x] Customer REST controller tests (13 passed)
- [x] Postman Customer API collection (29 requests)
- [x] Sample customers in local MongoDB
- [x] End-to-end integration testing for Customer module
- [x] Merge everyone's Postman requests into one collection *(Fatima: `postman/Group3_Integration_Test.postman_collection.json`)*

**Innovation feature**
- [x] Automatic API request logging in MS2
- [x] Reactive MongoDB log storage
- [x] Administrator-only activity logs endpoint
- [x] React API Activity Dashboard
- [x] Request statistics, response times and status filters

**Final responsibilities**
- [x] Full group integration testing *(Fatima: one end-to-end run through MS2 covering every role)*
- [x] Final documentation review *(Fatima: README rewritten for the finished system)*
- [ ] Individual reflection report
- [ ] Presentation preparation

---


## Role 4 – Order + Business Rules (Fatima, taken over from Ildaphonse)

**Microservice 1 – Order**
- [x] Order entity (`Order`, `OrderItem`, `OrderStatus`): ID, customer ID, products and quantities, total amount, order date, shipping address, status (Placed / Processing / Shipped / Delivered / Cancelled)
- [x] Validation: required fields, quantities > 0
- [x] `OrderRepository` extending `ReactiveMongoRepository`, with `findByCustomerIdOrderByOrderDateDesc`
- [x] `OrderService` returning `Mono` / `Flux`, with an error when an order isn't found
- [x] REST controller (`OrderController`): GET all, GET by ID, GET by customer, place order, update address, update status, cancel, delete
- [x] Thymeleaf pages: place order (pick products and quantities), order details, customer order history, update status, cancel

**Shared job: business rules from the spec**
- [x] Calculate the order total
- [x] Reduce product stock using Role 2's `decreaseStock()`
- [x] Reject the order if there isn't enough stock
- [x] Only allow Placed → Processing → Shipped → Delivered (plus Cancel), and reject invalid changes

**Microservice 2 – Order endpoints**
- [x] `/api/orders` via WebClient (`OrderGatewayController`, `OrderGatewayService`): get all, get by ID, by customer, place, update, update status, cancel, delete

**React – Order pages**
- [x] Place-order page: choose products and quantities, show the total
- [x] Order details and customer order history
- [x] Update status and cancel buttons

**Testing and data**
- [x] Unit tests: `OrderServiceTest` (18), `OrderControllerTest` (10), MS2 `OrderGatewayServiceTest` (9)
- [x] Postman requests for every order endpoint, in MS1 and through MS2 (`Group3_Role4_Order_Postman_Collection.json`)
- [x] Sample orders in MongoDB (`OrderDataInitializer`)
- [x] Innovation feature: order status timeline, recording every status change with its time, shown on the order details page

---

## Everyone

- [ ] Names, student numbers and submission date at the top of every code file you write
- [ ] Clear function names with a comment explaining each one
- [ ] Commit under your own name (this is your evidence for the reflection report)
- [ ] Use the agreed field names and `/api/...` URLs so React and the backend match
- [ ] Present your own part in the demo: Thymeleaf, Postman, then React
- [ ] Submit your own reflection report on Luminate before the presentation

## Key dates

| When | What |
|---|---|
| Thu Dec 10 | Security on, everything connected, tests and Postman done |
| Sun Dec 13 | Full practice demo, file headers checked, zip ready |
| Mon Dec 14, 11:59 pm | Submit `Group3_COMP303-<section>_Project.zip` (20% off per day late) |
| Tue Dec 15 | Presentation |
