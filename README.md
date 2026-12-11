# LifeLink – Blood Bank Management System

LifeLink is a web-based Blood Bank Management System developed to manage blood donors, hospitals, blood requests, donations, blood stock, and blood issues.

## Features

- Admin Login and Dashboard
- Donor Management
- Hospital Management
- Blood Request Management
- Donation Management
- Blood Stock Management
- Blood Issue Management
- Public Donor Registration
- Public Blood Request
- About Us and Contact Us

## Technologies Used

- Java
- Spring Boot
- Spring MVC
- Thymeleaf
- HTML, CSS, JavaScript
- JDBC
- Microsoft SQL Server
- Maven

## Requirements

- JDK 25
- SQL Server
- Maven (or Maven Wrapper)
- Visual Studio Code or another Java IDE

## Project Setup

1. Download or clone this repository.
2. Create a SQL Server database named `LifeLinkDB`.
3. Configure your own database connection in `application-local.properties`.
4. Make sure your SQL Server database contains the required LifeLink tables.
5. Open the project folder in VS Code.
6. Run the application using:

```powershell
$env:JAVA_TOOL_OPTIONS="-Djava.library.path=C:\path\to\your\auth"
.\mvnw.cmd spring-boot:run
```

7. Open your browser:

http://localhost:8080/

## Database Configuration

The application requires a configured SQL Server database. Do not use someone else's database credentials. Configure your own local database connection.

## Author

LifeLink Web Project

## License

No license has been specified yet.
