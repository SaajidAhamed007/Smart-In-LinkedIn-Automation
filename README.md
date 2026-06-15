# SmartIn – AI-Powered LinkedIn Content Platform

A production-ready AI-powered LinkedIn content management platform built with Spring Boot, React, MySQL, and OpenAI. SmartIn enables professionals to generate, manage, and publish high-quality LinkedIn content directly from a centralized platform using secure LinkedIn OAuth integration.

This project demonstrates modern SaaS architecture patterns including OAuth authentication, JWT-based security, AI integration, RESTful API design, and third-party API communication.

---

# Problem Statement

Creating consistent LinkedIn content is time-consuming for students, developers, and professionals.

Common challenges include:

* Writer's block when creating posts
* Maintaining a consistent professional presence
* Managing multiple post drafts
* Publishing content manually
* Converting technical achievements into engaging content

SmartIn solves these challenges by leveraging AI to generate professional LinkedIn posts and enabling direct publishing through LinkedIn APIs.

---

# System Architecture

```text
            ┌─────────────┐
            │    Client   │
            └──────┬──────┘
                   │
                   ▼
          ┌─────────────────┐
          │ React Frontend  │
          └──────┬──────────┘
                 │ REST API
                 ▼
        ┌─────────────────────┐
        │ Spring Boot Backend │
        └──────┬───────┬──────┘
               │       │
               ▼       ▼
         ┌────────┐ ┌────────────┐
         │ MySQL  │ │ OpenAI API │
         └────────┘ └────────────┘
                           │
                           ▼
                  ┌────────────────┐
                  │ LinkedIn APIs  │
                  └────────────────┘
```

---

# Core Features

## AI-Powered Content Generation

Generate professional LinkedIn posts using OpenAI based on user prompts, achievements, projects, certifications, and technical experiences.

## LinkedIn OAuth Authentication

Secure account linking using LinkedIn OAuth 2.0.

Features:

* OAuth login flow
* Access token management
* Secure authorization

## Direct LinkedIn Publishing

Publish generated content directly to LinkedIn without leaving the platform.

## Draft Management

Manage content efficiently through:

* Create drafts
* Update drafts
* Delete drafts
* Save for future publishing

## JWT-Based Security

Secure authentication using:

* JWT Access Tokens
* Stateless session management
* Protected API endpoints

## RESTful API Architecture

Well-structured APIs supporting:

* Authentication
* Content generation
* Draft management
* Publishing workflows

---

# Tech Stack

## Frontend

* React
* Tailwind CSS
* Axios

## Backend

* Java 25
* Spring Boot 3
* Spring Security
* Spring Data JPA

## Database

* MySQL

## AI Integration

* OpenAI API

## External Services

* LinkedIn OAuth 2.0
* LinkedIn Publishing API

## Infrastructure

* Docker
* Docker Compose

---

# Running the Project

## Prerequisites

* Java 25
* Maven
* MySQL
* Node.js
* Docker (Optional)

## Backend

```bash
mvn clean install
mvn spring-boot:run
```

## Frontend

```bash
npm install
npm run dev
```

---

# Engineering Concepts Demonstrated

* OAuth 2.0 Authentication
* JWT Authorization
* REST API Design
* Third-Party API Integration
* AI-Powered Content Generation
* Stateless Authentication
* Layered Architecture
* Docker Containerization
* Secure Credential Management

---

# Future Improvements

* Scheduled Post Publishing
* Post Analytics Dashboard
* AI Content Optimization
* Content Templates Library
---

# Author

**Saajid Ahamed**

GitHub: https://github.com/SaajidAhamed007
