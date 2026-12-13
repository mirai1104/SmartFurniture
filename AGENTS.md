- trả lời bằng tiếng việt
# Smart Furniture AI Shop
- Backend: Java 25, Spring Boot, Maven (`backend/pom.xml`), base package `com.smartfurniture.backend`, REST API under `/api/v1/...`.
- Database: MySQL (`com.mysql.cj.jdbc.Driver`).
- Frontend: React + TypeScript (`frontend/`).
- AI: Google Gemini via Spring AI (`gemini-2.5-flash`).

## Rules
- Only read files explicitly needed for the current task; do not scan unrelated folders.
- Keep changes strictly scoped to the requested feature; never hardcode `GEMINI_API_KEY` or DB passwords.
- Use Java `record` for DTOs and constructor injection.
- Run targeted verification (`.\backend\mvnw.cmd -f backend\pom.xml test-compile`) before finishing backend tasks.
## Vietnamese Typography & Encoding Rules (Strict)
- All source files must be UTF-8 encoded, and all Vietnamese text literals MUST use precomposed Unicode (**NFC**), never decomposed combining diacritics (**NFD**).
- Keep frontend `.tsx`, `.ts`, `.html` and `.css` sources in NFC. Verify with `npm --prefix frontend run build`.
- Load Be Vietnam Pro for UI/body and Lora for serif headings from Google Fonts with `&subset=vietnamese` in `frontend/index.html`. Define both globally in `frontend/src/index.css`. Page and component styles must inherit these fonts or reuse `--font-sans` and `--font-serif`.
