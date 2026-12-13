📌 Overview

DemandIQ is a Dynamic Pricing and Demand Intelligence Platform designed to help businesses analyze demand patterns, monitor sales performance, manage inventory and make informed pricing decisions.

The platform provides centralized business management, demand analytics, demand prediction and dynamic pricing recommendations across multiple industries.

✨ Key Features

🏢 Business Management

Manage business information and industry details.

Manage multiple outlets and locations.

Maintain products and services.

💰 Sales & Booking Management

Manage sales and booking transactions.

Track transaction amounts and statuses.

Monitor business performance.

📦 Inventory & Capacity Management

Track inventory and capacity information.

Monitor resource availability.

Manage inventory records.

📈 Demand Intelligence

View demand analytics and summary reports.

Analyze product-level demand.

Generate demand predictions using historical sales data.

🎯 Dynamic Pricing

Generate dynamic pricing recommendations.

Review and manage price approvals.

Maintain price history.

🔐 Authentication & Security

User registration and login.

JWT-based authentication.

Spring Security integration.

Role-based access control.

🛠️ Technology Stack

Category

Technologies

💻 Programming Language

Java

⚙️ Backend Framework

Spring Boot

🔄 ORM Framework

Hibernate

🗄️ Persistence Framework

Spring Data JPA

🔐 Security

Spring Security, JWT

🛢️ Database

MySQL

🎨 Frontend

HTML5, CSS3, JavaScript

🔗 API

RESTful APIs

📦 Build Tool

Maven

🧰 IDE

IntelliJ IDEA

🧪 API Testing

Postman

🌿 Version Control

Git, GitHub

🏗️ Project Architecture

The backend follows a layered architecture to maintain separation of concerns and organized code management.

Layer

Responsibility

Controller

Handles REST API requests

Service

Implements business logic

Repository

Performs database operations

Entity

Defines database entities and relationships

DTO

Transfers data between application layers

Security

Handles authentication and authorization

📂 Project Structure

Dynamic-Pricing-Demand-Intelligence-Platform/
│
├── 📁 Frontend/
│   ├── index.html
│   ├── login.html
│   ├── app.js
│   ├── styles.css
│   └── india-map.svg
│
├── 📁 Dynamic-Pricing-Demand-Intelligence-Platform/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   └── test/
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
└── README.md

🔗 API Modules

Module

Base Endpoint

Authentication

/api/auth

Business Management

/api/businesses

Outlet Management

/api/outlets

Products & Services

/api/products-services

Sales & Bookings

/api/sales-bookings

Inventory & Capacity

/api/inventory-capacity

Demand Analytics

/api/demand-analytics

Demand Prediction

/api/demand-prediction

Dynamic Pricing

/api/dynamic-pricing

Price Approvals

/api/price-approvals

🚀 Installation & Setup

📋 Prerequisites

Java Development Kit (JDK)

MySQL Server

Maven

IntelliJ IDEA

Web Browser

VS Code with Live Server (optional)

1️⃣ Clone the Repository

git clone https://github.com/agilandeswarin/Dynamic-Pricing-Demand-Intelligence-Platform.git

2️⃣ Configure the Database

Create the MySQL database:

CREATE DATABASE dynamic_platform;

Configure the database connection in the backend application.properties file.

Use environment variables for database credentials instead of hardcoding passwords.

3️⃣ Configure JWT

Set the JWT_SECRET environment variable with a secure signing key before starting the application.

4️⃣ Run the Backend

Navigate to the backend project directory:

cd Dynamic-Pricing-Demand-Intelligence-Platform/Dynamic-Pricing-Demand-Intelligence-Platform

Start the Spring Boot application:

mvn spring-boot:run

Backend URL:

http://localhost:8080

5️⃣ Run the Frontend

Open the Frontend folder.

Open index.html using VS Code Live Server.

Access the application through your browser.

Ensure the API base URL in app.js matches your backend URL.

🎯 Project Objective

DemandIQ aims to transform business sales, inventory and demand information into actionable insights that support informed pricing decisions, better demand management and improved business performance.

👩‍💻 Project Information

Detail

Description

Project Name

DemandIQ

Project Domain

Dynamic Pricing & Demand Intelligence

Backend

Java, Spring Boot

Database

MySQL

Frontend

HTML, CSS, JavaScript

Repository

GitHub
