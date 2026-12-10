# Hospital Management System

**Course project · SWER351 / SWER005**

The Hospital Management System is a JavaFX desktop application for hospital administrators, receptionists, and doctors. It uses a shared relational database for user accounts, patients, appointments, doctors, departments, and medical records. Each role has a dashboard with shortcuts to the screens available to that role.

## Team contributions

| Team member | Contribution |
| --- | --- |
| Nagham Wahdan | Built the JavaFX and JDBC foundation, authentication, session and permission handling, user administration, and doctor account linking. Integrated the team modules into the shared dashboard and applied the medical theme. |
| Dima Sbieh | Implemented patient and appointment management, including data access, service-layer validation, search, appointment status changes, and role-specific controls. |
| Hala Jaber | Implemented the doctor module, including the doctor’s appointment schedule, medical-record entry and editing, and patient history. |

## Features and access

| Feature | Administrator | Receptionist | Doctor |
| --- | --- | --- | --- |
| User accounts | Create accounts, assign roles, link doctor profiles, reset passwords, and activate or deactivate accounts | — | — |
| Patients | View, search, add, edit, delete | View, search, add, edit | View and search |
| Appointments | View, search, book, edit, change status, delete | View, search, book, edit, change status | View own schedule in **My Appointments** |
| Doctors and departments | Browse and search directories | Browse and search directories | — |
| Medical records and patient history | — | — | View own records and patient history; add and edit records for eligible appointments |

The table describes the screens exposed by the integrated dashboard. A doctor account must be linked to a doctor profile before it can sign in. The clinical module uses that profile to load the doctor's appointments and records. The database stores account passwords as BCrypt hashes.

## Technology and project structure

- **Java 21 and JavaFX** for the desktop interface and role-based navigation.
- **Maven** for dependency management, compilation, and launching the application.
- **MariaDB or MySQL** for relational storage, accessed through MariaDB Connector/J and JDBC.

| Path | Responsibility |
| --- | --- |
| [`src/main/java/hospital/auth`](src/main/java/hospital/auth) | Authentication, permissions, account administration, and administrator setup |
| [`src/main/java/hospital/ui`](src/main/java/hospital/ui) | Navigation, dashboards, patient and appointment screens, and searchable directories |
| [`src/main/java/hospital/dao`](src/main/java/hospital/dao), [`service`](src/main/java/hospital/service), [`model`](src/main/java/hospital/model) | Data access, business validation, and patient and appointment models |
| [`src/main/java/hospital/doctor`](src/main/java/hospital/doctor), [`medical`](src/main/java/hospital/medical) | Doctor schedule, medical-record forms and repositories, and patient history |
| [`src/main/resources/hospital`](src/main/resources/hospital) | JavaFX stylesheet and sign-in image |
| [`sql`](sql) | Schema, demonstration data, and doctor account migration |

## Install and run

Use JDK 21, Maven, and a running MariaDB or MySQL server. Run Maven commands from the project root containing `pom.xml`. Check `mvn -v` to confirm Maven is using JDK 21.

### 1. Set up the database

For a fresh database, run these scripts in order using Navicat or another SQL client:

1. [`01_Hospital_Management_Database.sql`](sql/01_Hospital_Management_Database.sql) creates `HospitalDB`, its tables, and demonstration data.
2. [`02_Users_Doctor_Link.sql`](sql/02_Users_Doctor_Link.sql) links `Users.DoctorID` to the `Doctor` table. This migration runs once.

For an existing `HospitalDB`, confirm that its schema matches the project. Run the second script only if the doctor link has yet to be added. Use `SHOW CREATE TABLE HospitalDB.Users;` to inspect the column and its constraints.

### 2. Set the connection variables

In a Bash or Zsh terminal, replace `YOUR_DB_USERNAME` with the database account name. Update the host, port, or database name in the URL if your installation differs.

```sh
export HOSPITAL_DB_URL='jdbc:mariadb://127.0.0.1:3306/HospitalDB'
export HOSPITAL_DB_USER='YOUR_DB_USERNAME'
printf 'Database password: '
read -rs HOSPITAL_DB_PASSWORD
printf '\n'
export HOSPITAL_DB_PASSWORD
```

The prompt takes the database account password. The administrator password for the application is set in the next step.

### 3. Create the first administrator

Run the bootstrap command once for a fresh database, from the terminal. When prompted, choose an application password of at least 12 characters and at most 72 UTF-8 bytes. If your database already has an initialized administrator, use the existing account.

```sh
mvn compile exec:java -Dexec.mainClass=hospital.auth.BootstrapAdmin
```

### 4. Start JavaFX

```sh
mvn javafx:run
```

Sign in as `admin` using the password set during bootstrap. In **Manage Users**, create a receptionist account and a doctor account for the demonstration. Select an existing doctor profile when creating the doctor account.

To run in IntelliJ IDEA, open the folder containing `pom.xml` as a Maven project, select JDK 21, and create a Maven run configuration with the goal `javafx:run`. Add the same three connection variables to that configuration.

## Suggested demonstration

1. **Administrator** — Sign in, create a staff account, and browse the Doctors and Departments directories.
2. **Receptionist** — Find a patient, book an appointment with a doctor, and change its status.
3. **Doctor** — Open **My Appointments** to find the booking, add a medical record for an eligible appointment, and review it in **Patient History**.
4. **Role access** — Sign out and switch roles to verify that the sidebar and available actions match the active account.
