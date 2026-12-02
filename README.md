# 🎓 Time Management for Educational Institutions

A centralized academic scheduling, faculty teaching-hour tracking, attendance management, and campus announcement web application built with **Java** and **Spring Boot**.

It replaces scattered spreadsheets and paper registers with one secure portal where **Admins** schedule conflict-free classes, **Faculty** mark attendance and track teaching hours, and **Students** check their daily timetable and attendance percentages.

---

## 📋 Table of Contents

- [✨ Key Features](#-key-features)
- [👥 User Roles Explained Simply](#-user-roles-explained-simply)
- [🛠️ Technologies Used (Beginner Guide)](#️-technologies-used-beginner-guide)
- [📁 Simple Project Structure](#-simple-project-structure)
- [🗄️ Database Design & ER Diagram](#️-database-design--er-diagram)
- [💻 Prerequisites (Windows)](#-prerequisites-windows)
- [⚡ Quick Setup (Windows Double-Click)](#-quick-setup-windows-double-click)
- [🚀 How to Run Manually (PowerShell Step-by-Step)](#-how-to-run-manually-powershell-step-by-step)
- [🌐 Localhost Links & Key Pages](#-localhost-links--key-pages)
- [🔐 Safe First-Time Setup (Without Demo Data)](#-safe-first-time-setup-without-demo-data)
- [🐳 Optional: Run with Docker](#-optional-run-with-docker)
- [🧪 Running Automated Tests](#-running-automated-tests)
- [🛟 Troubleshooting (Common Windows Issues)](#-troubleshooting-common-windows-issues)
- [📸 Screenshots](#-screenshots)
- [🔮 Future Improvements](#-future-improvements)
- [👨‍💻 Author & Project Info](#-author--project-info)

---

## ✨ Key Features

- **🚫 Automatic Scheduling Conflict Detection:** Stops double-booking before a class is saved. If a teacher, classroom, or student batch already has an overlapping class on that weekday, the system blocks it and explains why.
- **⏱️ Faculty Scheduled Teaching Hours:** Automatically calculates daily and weekly teaching hours from active timetable entries without double-counting overlapping slots.
- **✅ Session-Based Attendance Tracking:** Faculty mark students as **Present**, **Late**, or **Absent** for their assigned classes. Duplicate marks for the same student and session are blocked automatically.
- **📊 Real-Time Student Dashboard & Low-Attendance Alerts:** Students see today's classes, course-wise attendance percentages, and automatic warnings if attendance drops below the minimum threshold (default **75%**).
- **📅 Calendar Export (`.ics`):** Export personal or institutional timetables into Google Calendar, Outlook, or Apple Calendar via a built-in Jakarta Servlet feed.
- **📄 Reports, Print View & CSV/JSON Export:** Filter attendance reports by course or date range, print clean summaries, or export to CSV/JSON.
- **🔒 Role-Based Security:** Passwords are encrypted with **BCrypt** (a secure one-way hashing algorithm), forms are protected against **CSRF** (cross-site request forgery), and users can only view data allowed for their role.

---

## 👥 User Roles Explained Simply

| Role | Who is it for? | What can they do? |
|---|---|---|
| 🛠️ **Admin** | Academic coordinator or registrar | Creates users, departments, courses, classrooms, and student batches (cohorts); builds the weekly timetable; checks faculty teaching hours; publishes announcements; views reports and live system diagnostics. |
| 👩‍🏫 **Faculty** | Professors and instructors | Views today's and weekly teaching schedule; marks or updates attendance **only for their own assigned classes**; tracks their scheduled teaching hours; exports class attendance reports. |
| 🎒 **Student** | Enrolled students | Views personal daily and weekly timetable; checks attendance percentage per course; gets low-attendance warnings; reads student announcements; exports personal timetable to `.ics`. |

---

## 🛠️ Technologies Used (Beginner Guide)

- **Java (JDK 21+ target, tested on JDK 25):** The core programming language powering the application.
- **Spring Boot (`3.5.9`):** A Java framework that handles web requests, database connections, and server startup automatically without manual XML configuration.
- **Spring Security 6:** Manages login, logout, password hashing (**BCrypt**), and page permissions for each role.
- **Spring Data JPA & Hibernate:** **ORM** (*Object-Relational Mapping*) tools that automatically convert Java classes into MySQL database tables and queries.
- **Pure JDBC (`PreparedStatement` & `DataSource`):** Direct SQL database connectivity used in the analytics and audit diagnostic layer alongside JPA.
- **Jakarta `HttpServlet`:** Standard Java web servlets (`/servlet/timetable-feed` and `/servlet/system-diagnostics`) running inside Spring Boot's embedded Tomcat server.
- **Thymeleaf + Bootstrap 5:** **Thymeleaf** fills HTML templates with live data from Java, and **Bootstrap 5** provides the clean, mobile-friendly layout.
- **MySQL 8:** The relational database storing all users, schedules, and attendance records.
- **Apache Maven (`3.9.9` via `mvnw.cmd`):** The build tool that downloads required Java libraries and packages the project automatically.
- **JUnit 5, Mockito & H2:** Testing tools used to verify business rules and security automatically without touching your real MySQL database.

---

## 📁 Simple Project Structure

```text
edu-time-management/
├── setup.bat                      # Windows one-click setup wizard (checks tools & builds .env)
├── run.bat                        # Windows one-click launcher (starts app at localhost:8080)
├── pom.xml                        # Lists Java version and project libraries (Maven config)
├── mvnw.cmd                       # Windows Maven Wrapper (downloads Maven automatically)
├── .env.example                   # Sample environment variables template
├── docs/                          # ER diagram, project report, testing & screenshot guides
└── src/
    ├── main/
    │   ├── java/com/edutime/
    │   │   ├── config/            # Security rules, startup admin & demo seeders, servlet setup
    │   │   ├── controller/        # Handles web page requests (Admin, Faculty, Student, Reports)
    │   │   ├── core/              # OOP interfaces, conflict rules, generics, CSV/JSON/ICS exporters
    │   │   ├── dto/               # Form data objects with input validation rules
    │   │   ├── entity/            # Java classes mapped to MySQL tables
    │   │   ├── exception/         # Custom errors and user-friendly error page handler
    │   │   ├── jdbc/              # Pure JDBC analytics and transaction DAOs
    │   │   ├── repository/        # Database query interfaces (Spring Data JPA)
    │   │   ├── security/          # Login user details and role-based redirects
    │   │   ├── service/           # Business logic, conflict checks, workload & attendance math
    │   │   │   └── concurrency/   # Thread-safe ReentrantLock scheduling & async worker tasks
    │   │   └── servlet/           # Jakarta HttpServlet endpoints (.ics calendar & diagnostics)
    │   └── resources/
    │       ├── application.properties      # Main app & database settings
    │       ├── application-dev.properties  # Settings for local demo mode
    │       ├── sql/schema.sql              # Complete MySQL 8 table creation script
    │       ├── static/                     # Custom CSS styles and JavaScript helpers
    │       └── templates/                  # Thymeleaf HTML pages for each role
    └── test/                      # Automated unit & integration tests (isolated H2 database)
```

---

## 🗄️ Database Design & ER Diagram

> An **ER (Entity-Relationship) Diagram** shows how database tables connect to one another (for example, how a *Course* connects to a *Department* and *Timetable Entry*).

```mermaid
erDiagram
    DEPARTMENTS ||--o{ USERS : "has members"
    DEPARTMENTS ||--o{ COURSES : "offers"
    DEPARTMENTS ||--o{ COHORTS : "contains"
    COHORTS ||--o{ USERS : "groups students"
    COHORTS ||--o{ TIMETABLE_ENTRIES : "attends"
    CLASSROOMS ||--o{ TIMETABLE_ENTRIES : "hosts"
    COURSES ||--o{ TIMETABLE_ENTRIES : "scheduled in"
    USERS ||--o{ TIMETABLE_ENTRIES : "faculty teaches"
    TIMETABLE_ENTRIES ||--o{ CLASS_SESSIONS : "records session"
    CLASS_SESSIONS ||--o{ ATTENDANCE_RECORDS : "tracks marks"
    USERS ||--o{ ATTENDANCE_RECORDS : "student marked"
```

- Full normalized MySQL 8 DDL script: [`src/main/resources/sql/schema.sql`](src/main/resources/sql/schema.sql)
- Detailed schema notes & full table columns: [`docs/ER_DIAGRAM.md`](docs/ER_DIAGRAM.md)

---

## 💻 Prerequisites (Windows)

Before running the project, make sure you have these installed on your Windows computer:

1. **Java Development Kit (JDK) 21 or newer**
   - Check in **PowerShell** by running: `java -version`
   - Expected output: shows version `21` or higher (for example, `java version "25.0.5.0.3"`).
2. **MySQL Server 8.0** (running locally on port `3306`)
   - Check in **PowerShell** or **MySQL Command Line Client** with: `mysql --version`
   - Expected output: `mysql Ver 8.0.xx for Win64...`
3. **Internet connection (first run only)**
   - Needed the very first time so `mvnw.cmd` can download Apache Maven `3.9.9` and project libraries automatically. *(You do NOT need to install Maven separately.)*

---

## ⚡ Quick Setup (Windows Double-Click)

If you are on **Windows 10 or Windows 11**, you can set up and launch the project without typing PowerShell commands manually:

1. **Double-click `setup.bat`** inside the `edu-time-management` folder.
   - It automatically checks **Java 21+**, **Maven Wrapper (`mvnw.cmd`)**, and **MySQL 8**.
   - It asks for your local MySQL username/password (input is hidden) and lets you choose **Development Demo Mode** (`dev`) or **Clean Production Mode** (`prod`).
   - It saves your choices into a local `.env` file (ignored by Git) without overwriting existing files unless you ask it to.
2. **Double-click `run.bat`** to start the web application.
   - Keep the terminal window open while using the app (`Ctrl + C` stops the server).
3. **Open your browser** to [http://localhost:8080/login](http://localhost:8080/login) and sign in!

---

## 🚀 How to Run Manually (PowerShell Step-by-Step)

The fastest way to try the application locally is **Development Demo Mode (`dev`)**, which automatically creates the `edu_time_db` tables in MySQL and adds sample departments, courses, classrooms, timetables, attendance records, and test logins.

### Step 1: Open PowerShell in the Project Folder
1. Open the **Start Menu**, type `PowerShell`, and open **Windows PowerShell**.
2. Move into the project folder by running:

```powershell
cd C:\Users\Sahil\.gemini\antigravity\scratch\edu-time-management
```
*(If you placed the project in a different folder, replace the path above with your project folder path.)*

### Step 2: Ensure MySQL 8 Is Running
Make sure your local **MySQL80** Windows service is running (via **Services** app or **MySQL Workbench**). You do not need to create the `edu_time_db` database manually because the connection URL includes `createDatabaseIfNotExist=true`.

### Step 3: Set Database Credentials & Demo Mode in PowerShell
In the **same PowerShell window**, enter your local MySQL username and password (replace `your_mysql_password` with your actual MySQL root password):

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:SPRING_PROFILES_ACTIVE="dev"
```

> 💡 **What do these `$env:` commands do?** They temporarily pass your MySQL password and active profile (`dev`) to the app in this PowerShell session so you never have to hardcode passwords inside project files.

### Step 4: Start the Application
In the **same PowerShell window**, run:

```powershell
.\mvnw.cmd spring-boot:run
```

**What you should expect to see:**
- On the first run, Maven downloads dependencies (this takes ~30–60 seconds).
- Then Spring Boot starts up and prints lines ending with:
  ```text
  Development demo dataset seeded successfully.
  Started EduTimeApplication in X.XXX seconds
  ```
- Leave this PowerShell window open while using the app. *(Press `Ctrl + C` in PowerShell whenever you want to stop the server.)*

### Step 5: Open the App in Your Browser
Once the server is running, open Chrome, Edge, or any browser and click:

- 🌐 **Application Home:** [http://localhost:8080](http://localhost:8080)
- 🔑 **Login Page:** [http://localhost:8080/login](http://localhost:8080/login)
- ❤️ **Health Check:** [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

#### Development-Only Demo Logins (Active only in `dev` mode)
Use any of these locally seeded accounts on the login page (password for all demo accounts: **`DemoPass@2026`**):

| Role | Email |
|---|---|
| **Admin** | `admin.demo@edutime.local` |
| **Faculty** | `priya.nair@edutime.local` |
| **Student** | `aarav.sharma@edutime.local` |

> ⚠️ **Important:** Demo accounts are created **only** when `SPRING_PROFILES_ACTIVE=dev` runs on an empty database. Never use `dev` mode or demo passwords in production.

---

## 🌐 Localhost Links & Key Pages

After signing in at [http://localhost:8080/login](http://localhost:8080/login), each role is automatically redirected to its own dashboard. You can also jump directly to any of these local pages:

| Area | Localhost URL | Who can access? |
|---|---|---|
| **Login** | [http://localhost:8080/login](http://localhost:8080/login) | Everyone |
| **Admin Dashboard** | [http://localhost:8080/admin/dashboard](http://localhost:8080/admin/dashboard) | Admin |
| **Admin User Management** | [http://localhost:8080/admin/users](http://localhost:8080/admin/users) | Admin |
| **Admin Timetable & Conflict Guard** | [http://localhost:8080/admin/timetable](http://localhost:8080/admin/timetable) | Admin |
| **Admin Faculty Workload** | [http://localhost:8080/admin/workload](http://localhost:8080/admin/workload) | Admin |
| **Admin JDBC & Thread Diagnostics** | [http://localhost:8080/admin/diagnostics](http://localhost:8080/admin/diagnostics) | Admin |
| **Diagnostics Servlet (JSON)** | [http://localhost:8080/servlet/system-diagnostics](http://localhost:8080/servlet/system-diagnostics) | Admin |
| **Faculty Dashboard** | [http://localhost:8080/faculty/dashboard](http://localhost:8080/faculty/dashboard) | Faculty |
| **Faculty Attendance Marking** | [http://localhost:8080/faculty/attendance](http://localhost:8080/faculty/attendance) | Faculty |
| **Student Dashboard** | [http://localhost:8080/student/dashboard](http://localhost:8080/student/dashboard) | Student |
| **Student My Attendance** | [http://localhost:8080/student/attendance](http://localhost:8080/student/attendance) | Student |
| **Academic Reports & Exports** | [http://localhost:8080/reports](http://localhost:8080/reports) | Admin & Faculty |
| **Printable Report View** | [http://localhost:8080/reports/print](http://localhost:8080/reports/print) | Admin & Faculty |
| **Calendar Export (`.ics`)** | [http://localhost:8080/servlet/timetable-feed?format=ics](http://localhost:8080/servlet/timetable-feed?format=ics) | Any signed-in user |

---

## 🔐 Safe First-Time Setup (Without Demo Data)

If you want a **clean production-style database** with your own Administrator account instead of demo data:

1. Open **MySQL Workbench** or **MySQL Command Line Client** and run [`src/main/resources/sql/schema.sql`](src/main/resources/sql/schema.sql) to create the `edu_time_db` tables.
2. In **Windows PowerShell** inside the project folder, set your database password and your initial admin credentials:
   ```powershell
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="your_mysql_password"
   $env:SPRING_PROFILES_ACTIVE="prod"
   $env:APP_BOOTSTRAP_ADMIN_EMAIL="admin@institution.edu"
   $env:APP_BOOTSTRAP_ADMIN_PASSWORD="YourStrongPassword123!"
   .\mvnw.cmd spring-boot:run
   ```
3. Sign in at [http://localhost:8080/login](http://localhost:8080/login) using the admin email and password you configured.

---

## 🐳 Optional: Run with Docker

If you have **Docker Desktop** installed and prefer not to set up MySQL manually:

1. Copy `.env.example` to `.env` and fill in `DB_PASSWORD`, `SPRING_PROFILES_ACTIVE`, and admin bootstrap values.
2. In PowerShell inside the project folder, run:
   ```powershell
   docker compose up --build
   ```
3. Once both `edutime-mysql` and `edutime-app` start, open [http://localhost:8080/login](http://localhost:8080/login).

---

## 🧪 Running Automated Tests

The project includes **28 automated unit and integration tests** covering scheduling conflict detection, faculty teaching hours, attendance math, role-based security, pure JDBC queries, multithreading locks, and Jakarta Servlets.

Tests run against an **isolated in-memory H2 database**, so they will **never alter your MySQL data**.

Run this command in **PowerShell** inside the `edu-time-management` folder:

```powershell
.\mvnw.cmd test
```

**What you should expect to see:**
```text
Tests run: 28, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

For a breakdown of all test suites, see [`docs/TESTING.md`](docs/TESTING.md).

---

## 🛟 Troubleshooting (Common Windows Issues)

- **Error: `Communications link failure` or `Connection refused`:**
  Make sure your **MySQL80** service is running on port `3306` before running `.\mvnw.cmd spring-boot:run`.
- **Error: `Access denied for user 'root'@'localhost'`:**
  Double-check that `$env:DB_PASSWORD` in your current PowerShell window matches your MySQL `root` password.
- **Error: `Web server failed to start. Port 8080 was already in use`:**
  Another app is using port `8080`. Stop the other app or run on a different port with:
  ```powershell
  .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
  ```
  Then open [http://localhost:8081/login](http://localhost:8081/login).
- **Error: `JAVA_HOME is not set` or wrong Java version:**
  Verify `java -version` shows JDK 21 or newer, or set `$env:JAVA_HOME` to your JDK folder in PowerShell before running `.\mvnw.cmd`.

---

## 📸 Screenshots

Screenshots are not pre-bundled in the repository yet so that only real captures from your running application are shown. Once you start the app locally in `dev` mode, follow [`docs/SCREENSHOTS.md`](docs/SCREENSHOTS.md) to capture and embed screenshots of the Login screen, Admin Dashboard, Timetable Grid, Faculty Attendance Sheet, and Student Portal.

---

## 🔮 Future Improvements

- Holiday calendar exclusions and substitute-faculty assignment for individual class dates.
- Self-service password reset and profile update pages for Faculty and Students.
- Email or in-app notifications when a student's attendance falls below the threshold.
- Database-level range exclusion constraints when deployed on databases supporting interval exclusion indexes.

---

## 👨‍💻 Author & Project Info

- **Project Title:** Time Management for Educational Institutions
- **Program:** GUVI Academic Project
- **Author:** Sahil
- **Documentation & Reports:**
  - [Full Project Report](docs/PROJECT_REPORT.md)
  - [Database ER Diagram & Notes](docs/ER_DIAGRAM.md)
  - [Testing Guide](docs/TESTING.md)
  - [Contributing Guidelines](CONTRIBUTING.md)
  - [Changelog](CHANGELOG.md)
