# Email Service (Spring Boot + SMTP)

A clean, beginner-friendly **Email Service** REST API built with **Java 21**, **Spring Boot 3.5.6**, **Spring Web**, **Spring Mail (`JavaMailSender`)**, **Bean Validation**, and **Lombok** using a simple **Layered Architecture**.

---

## Table of Contents
1. [Core Concepts & Technologies Used (Theory)](#1-core-concepts--technologies-used-theory)
2. [End-to-End Workflow (Theory — Step by Step)](#2-end-to-end-workflow-theory--step-by-step)
3. [Local Setup & Environment Variables](#3-local-setup--environment-variables)
4. [End-to-End API Flow (All 2 APIs — Full URLs, Payloads & Expected Responses)](#4-end-to-end-api-flow-all-2-apis--full-urls-payloads--expected-responses)

---

## 1. Core Concepts & Technologies Used (Theory)

### What Is SMTP (Simple Mail Transfer Protocol)?
**SMTP** is the standard internet protocol used to **send (push)** outgoing emails from an application to a mail server (and between mail servers). Just like a postal drop-off counter accepts your letter and routes it to the receiver's address, your Spring Boot app connects to an SMTP server (such as `smtp.gmail.com`) to hand off the email for delivery.
- **Why Port `587` & `STARTTLS`?** Port `587` is the standard SMTP submission port for applications. Enabling `STARTTLS` (`mail.smtp.starttls.enable: true`, `required: true`) starts a plain connection and immediately upgrades it to an encrypted **TLS** tunnel before your username, password, and email content are sent.
- **SMTP Authentication (`mail.smtp.auth: true`) & App Password:** Mail providers reject unauthenticated senders to prevent spam. Gmail also blocks regular account passwords for third-party apps, so you generate a 16-character **App Password** (after enabling 2-Step Verification) and pass it via `MAIL_PASSWORD`.

### Spring Boot Starter Mail (`JavaMailSender` & `SimpleMailMessage`)
- **`spring-boot-starter-mail`** brings in Jakarta Mail + Spring's mail abstraction (`JavaMailSender`).
- Spring Boot automatically reads `spring.mail.*` from `application.yml` and registers a ready-to-use `JavaMailSender` bean.
- **`SimpleMailMessage`** is a lightweight Spring helper class for sending plain-text emails (`from`, `to`, `subject`, `text`) without writing low-level MIME or socket code.

### Externalized Configuration (Environment Variables)
Instead of hardcoding your port, Gmail address, or App Password inside `application.yml`, placeholders like `${MAIL_USERNAME}` and `${MAIL_PASSWORD}` inject secrets from your IDE or OS environment at runtime. This keeps credentials safe when pushing code to GitHub.

### Layered Design, Bean Validation & Global Exception Handling
- **Controller -> Service -> Mail Sender:** `EmailController` handles HTTP/JSON, `EmailService` builds and dispatches the message, and `EmailRequest` / `EmailResponse` DTOs keep API contracts clean.
- **Validation (`@Valid`):** `@NotBlank` and `@Email` reject malformed requests before any SMTP network call is attempted.
- **Global Exception Handling (`@RestControllerAdvice`):** `GlobalExceptionHandler` catches validation (`400`) and SMTP (`500`) errors in one place and returns a consistent `EmailResponse` JSON structure.

---

## 2. End-to-End Workflow (Theory — Step by Step)

### Step 1: Application Startup & Externalized SMTP Configuration
When `EmailApplication` starts, Spring Boot loads `application.yml` and resolves all server and mail settings strictly from **Environment Variables** (`SERVER_PORT`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`) so no email addresses or passwords are hardcoded in the repository.
- SMTP security properties enable authentication (`mail.smtp.auth: true`) and STARTTLS encryption (`mail.smtp.starttls.enable: true`, `required: true`) with 5-second connection, read, and write timeouts.
- Spring Boot's mail auto-configuration initializes a `JavaMailSender` bean from these properties.

---

### Step 2: HTTP Request Entry & DTO Validation
When a client (such as Bruno or another backend service) calls `POST /api/email/send`:
1. `EmailController` receives the JSON body and binds it into `EmailRequest`.
2. `@Valid` triggers **Jakarta Bean Validation** on `EmailRequest`:
   - `to`: must not be blank and must be a valid email format (`@NotBlank`, `@Email`).
   - `subject`: must not be blank (`@NotBlank`).
   - `body`: must not be blank (`@NotBlank`).
3. If any validation check fails, Spring never invokes `EmailService`; instead, `GlobalExceptionHandler` catches `MethodArgumentNotValidException` and returns `400 Bad Request` with field error details.

---

### Step 3: SMTP Email Dispatch (`EmailService`)
Once `EmailRequest` passes validation, `EmailController` delegates to `EmailService.sendEmail(request)`:
1. `EmailService` injects `JavaMailSender` and reads the sender address from `${spring.mail.username}`.
2. It constructs a `SimpleMailMessage` with `from`, `to`, `subject`, and `text` (body).
3. `mailSender.send(message)` opens an authenticated TLS connection to the configured SMTP server (e.g., `smtp.gmail.com:587`) and delivers the plain-text email.
4. `EmailController` wraps the result in `EmailResponse` (`status: "success"`, `message: "Email sent successfully to <recipient>"`) and returns `200 OK`.

---

### Step 4: Global Exception Handling
All exceptions across the service are handled in one place by `GlobalExceptionHandler` (`@RestControllerAdvice`) so clients always receive consistent `EmailResponse` JSON payloads:
- `MethodArgumentNotValidException` -> `400 Bad Request` (`status: "error"`, field validation summary)
- `MailException` (e.g., invalid SMTP App Password or unreachable mail server) -> `500 Internal Server Error` (`status: "error"`, mail failure message)
- `Exception` (fallback) -> `500 Internal Server Error` (`status: "error"`, unexpected error message)

---

## 3. Local Setup & Environment Variables

### Environment Variables (IntelliJ / PowerShell)
Set these before running `com.vtriom.email.EmailApplication` *(for Gmail, generate a 16-character App Password with 2-Step Verification enabled)*:
```text
SERVER_PORT=8085;MAIL_HOST=smtp.gmail.com;MAIL_PORT=587;MAIL_USERNAME=your-email@gmail.com;MAIL_PASSWORD=your-16-char-app-password
```

### Run & Test Locally
- **Base URL:** `http://localhost:8085`
- **Build & Compile Check:**
  ```powershell
  mvn clean test
  ```

---

## 4. End-to-End API Flow (All 2 APIs — Full URLs, Payloads & Expected Responses)

> **Conventions:**
> - Replace `8085` if you configured a different `SERVER_PORT`.
> - JSON `POST` requests require header: `Content-Type: application/json`

---

### 1. Health Check
- **Method:** `GET`
- **Full URL:** `http://localhost:8085/api/email/health`
- **Headers:** None
- **Request Payload:** None
- **Expected Response (`200 OK`):**
```json
{
  "status": "UP",
  "message": "Email service is running"
}
```

---

### 2. Send Plain-Text Email
- **Method:** `POST`
- **Full URL:** `http://localhost:8085/api/email/send`
- **Headers:** `Content-Type: application/json`
- **Request Payload:**
```json
{
  "to": "recipient@gmail.com",
  "subject": "Test Email from Spring Boot",
  "body": "Hello! This email was sent using Spring Boot and Bruno."
}
```
- **Expected Response (`200 OK`):**
```json
{
  "status": "success",
  "message": "Email sent successfully to recipient@gmail.com"
}
```
- **Error Response Examples:**
  - Invalid/missing fields (`400 Bad Request`):
    ```json
    {
      "status": "error",
      "message": "Validation failed: to: Invalid email address"
    }
    ```
  - SMTP authentication or delivery failure (`500 Internal Server Error`):
    ```json
    {
      "status": "error",
      "message": "Failed to send email: Authentication failed..."
    }
    ```
