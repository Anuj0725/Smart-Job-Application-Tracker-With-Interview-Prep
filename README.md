# Smart Job Application Tracker with Interview Prep
> *IT314 Software Engineering Project*

Cohort is a web application that helps students track job applications, log interview rounds, and prepare with personalized question mastery and privacy-preserving federated intelligence.

### 🛠️ Tech Stack
- **Frontend**: React 19, TypeScript, Vite, Tailwind CSS
- **Backend**: Java 21, Spring Boot 3.5, PostgreSQL 16
- **AI/ML**: Python 3.12, FastAPI, Flower (Federated Learning)

### 👥 Team
- **Backend**: Anuj Madhani, Harshit Goyal, Achintya Chandwani, Dev Bhavsar
- **Frontend**: Anshul Rai, Chinmay Dak, Abhishek Rathore
- **AI/ML**: Aaditya Kaushik, Nirmal Nakum, Ved Dhanani

### 📖 Docs
- [Overview](./docs/overview.md) • [Requirements](./docs/requirements.md) • [Tech Stack](./docs/tech-stack.md) • [Deploy on Render](./docs/deploy-render.md)

### 🚀 Run Locally
Needs Docker, Node.js 22 and (for the tests) Java 21.
```bash
cp .env.example .env
docker compose up -d --build            # database + API on http://localhost:8080
cd frontend && npm ci && npm run dev    # website on http://localhost:5173
```
To add the federated-learning service: `docker compose -f docker-compose.yml -f docker-compose.fl.yml up -d --build`.

### ✅ Tests
- **API**: `cd api && mvn verify` (coverage report in `api/target/site/jacoco`)
- **Frontend**: `cd frontend && npm test`
- **fl-service**: `cd fl-service && pip install ".[dev]" && pytest`
