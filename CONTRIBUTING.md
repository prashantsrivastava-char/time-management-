# Contributing Guidelines

Thank you for your interest in improving **Time Management for Educational Institutions**.

## Development Workflow

1. Create a feature branch from `main` (e.g., `feature/timetable-export` or `fix/attendance-filter`).
2. Follow the layered Spring MVC architecture (`controller` -> `service` -> `repository` -> `entity`).
3. Keep business rules and authorization checks in the service layer rather than controllers or templates.
4. Never commit `.env` files, database credentials, or personal data.
5. Add JUnit 5 unit tests and/or `@SpringBootTest` integration tests for new logic.
6. Run `./mvnw test` (Linux/macOS) or `.\mvnw.cmd test` (Windows) and verify all tests pass before opening a pull request.
