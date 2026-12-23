# Prescripto – Smart Doctor Appointment Management System

A Java-based healthcare management web application designed to simplify doctor appointment booking, schedule management, online consultations, digital prescriptions, and automated notifications.

## 🚀 Project Overview

Prescripto provides three separate role-based portals:

- **Patient Portal:** Search doctors, book appointments, manage appointments, and download prescriptions.
- **Doctor Portal:** Manage availability, accept or reject appointments, conduct online consultations, and issue digital prescriptions.
- **Admin Portal:** Manage doctors, patients, appointments, clinic settings, and dashboard analytics.

## 🛠️ Technologies Used

| Category | Technologies |
|---|---|
| Programming Language | Java |
| Backend | Java Servlets |
| Frontend | HTML5, CSS3, JavaScript, JSP |
| Database | H2 Database |
| Build Tool | Apache Maven |
| Server | Eclipse Jetty |
| Connection Pool | HikariCP |
| Security | BCrypt, CSRF Protection |
| Email Service | Brevo |
| Video Consultation | Jitsi Meet |
| PDF Generation | OpenPDF |

## ✨ Key Features

### 1. Patient Module
- Patient registration and secure login.
- Search doctors by specialization.
- Book online or in-clinic appointments.
- View, cancel, and reschedule appointments.
- Access digital prescriptions.
- Download prescription PDFs.
- Receive appointment notifications.

### 2. Doctor Module
- Secure doctor login.
- Doctor dashboard and appointment statistics.
- Accept, reject, and complete appointments.
- Manage availability and working schedules.
- Conduct online video consultations.
- Create and issue digital prescriptions.

### 3. Admin Module
- Admin authentication.
- Manage doctors and specializations.
- Manage registered patients.
- Monitor appointments.
- View dashboard analytics and reports.
- Manage clinic settings.
- Monitor email and reminder delivery.

### 4. Additional Features
- Automated appointment confirmation emails.
- Appointment reminders.
- Online video consultations using Jitsi Meet.
- Digital prescription generation.
- Secure authentication and session management.
- Responsive user interface.

## 📂 Project Structure

```text
Doctor-Appointment/
│
├── src/
│   └── main/
│       ├── java/
│       │   └── com/prescripto/
│       │       ├── controller/
│       │       ├── dao/
│       │       ├── model/
│       │       └── util/
│       │
│       └── webapp/
│           ├── WEB-INF/
│           ├── css/
│           ├── js/
│           ├── images/
│           └── JSP Pages
│
├── assets/
├── pom.xml
├── schema.sql
├── run.ps1
├── about.txt
└── README.md
```

## ⚙️ Installation and Setup

### Prerequisites

- Java Development Kit (JDK)
- Apache Maven
- Git (optional)

### Steps to Run

1. Clone or download this repository.
2. Open the project folder.
3. Configure the required environment variables for email functionality if needed.
4. Open PowerShell in the project directory.
5. Run the following command:

```powershell
.\run.ps1
```

6. Wait for the application server to start.

### Application URL

```text
http://localhost:8080/doctor-appointment
```

## 🗄️ Database

- H2 Database is used as the active database.
- HikariCP manages database connections.
- Versioned database migrations handle schema updates.
- `schema.sql` contains the base database schema and seed data.

## 📧 Email Integration

Brevo is integrated for transactional emails and automated appointment reminders.

Configure your email settings through local environment variables. Never upload API keys, passwords, or private configuration files to GitHub.

## 🔐 Security

- BCrypt password hashing.
- CSRF protection.
- Secure session management.
- HttpOnly session cookies.
- Input validation and HTML escaping.
- Authorization checks for sensitive operations.

## 👨‍💻 Developer

**Arvind Sharma**

Master of Computer Applications (MCA) – Artificial Intelligence and Machine Learning

GitHub: [ArvindSharma2712](https://github.com/ArvindSharma2712)

---

⭐ If you find this project interesting, consider giving the repository a star!

**Project:** Prescripto – Smart Doctor Appointment Management System
