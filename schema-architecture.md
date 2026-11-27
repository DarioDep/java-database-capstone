# Smart Clinic Architecture Design

## 1. Architecture Summary

Smart Clinic Management System is structured around a three-tier architecture (Presentation, Application, and Data layers) built with Spring Boot. The Presentation layer serves both web dashboards rendered with Thymeleaf and RESTful APIs for client/service interactions. The Application layer coordinates business logic, request handling, and security/validation across controllers and services. The Data layer combines relational persistence in MySQL (accessed via Spring Data JPA) with document/non-relational storage in MongoDB (accessed via Spring Data MongoDB) to support structured clinic records alongside flexible data.

## 2. Numbered Flow

1. A user or client sends an HTTP request (for a Thymeleaf dashboard view or a REST API endpoint) to the Presentation layer.
2. The request is routed to the appropriate MVC controller or REST controller in the Application layer, where authentication/authorization and input validation are handled.
3. The controller delegates business rules and workflows to the corresponding service layer components.
4. Based on the operation needed, the service layer invokes repository interfaces backed by Spring Data JPA (for MySQL) and/or Spring Data MongoDB (for MongoDB).
5. The database layer executes the query or document operation against MySQL or MongoDB and returns the persisted entities or documents.
6. The service layer processes the result, applies domain logic, and maps data into response models or view attributes.
7. The controller returns the HTTP response—either a rendered Thymeleaf HTML page or a structured API payload—back to the client.
