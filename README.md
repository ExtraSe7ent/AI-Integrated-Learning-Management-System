# VJU Learning - AI-Integrated Learning Management System

An AI-integrated **Flipped Classroom Learning Management System (LMS)** designed to support the full **before-class, in-class, and after-class** learning cycle. The platform combines role-based academic management with grounded RAG tutoring, automated study aids, AI-assisted grading, and a remote **Model Context Protocol (MCP)** server for connecting external AI assistants (Claude, ChatGPT, and Gemini).

## Bản Android

App Android (Capacitor, dùng lại FE) và cách demo: `docs/ANDROID.md`; tự dựng APK bằng `npm run android:build` trong `FE`.

## System Overview

- **Frontend (`FE/`)**: Role-based web application (React, TypeScript, Vite) providing dedicated workspaces for Students, Lecturers, Course Leaders, Deans, and Administrators.
- **Backend (`BE/`)**: Core LMS engine (Spring Boot, Java 17+; Docker image builds on JDK 21) handling business logic, role/class-scoped access control, encrypted file storage, and AI/RAG pipelines.
- **MCP Server (`MCP/`)**: Remote Streamable HTTP server (Node.js, OAuth 2.1 + PKCE) enabling lecturers to interact with their assigned classes directly from external AI applications.

---

## Core Functionalities

### 1. Flipped-Classroom Learning Cycle

- **Before Class (Self-Study)**:
  - Structured self-study sessions linked to lessons, PDF slides, and YouTube lecture videos.
  - Page-gated learning flow where students complete per-page comprehension quizzes before advancing.
  - Personal study notes and **Knowledge Gap** reporting on specific slide pages.
- **In Class (Live Classroom)**:
  - Real-time classroom polling with 6-digit session codes and QR code join.
  - Server-managed timers, hidden answers until reveal/timeout, live response distribution charts, and persistent per-student session history.
- **After Class (Assessment & Review)**:
  - Timed assignments supporting multiple-choice, fill-in-the-blank, and rubric-based essay questions, with optional question shuffling and anti-paste protection.
  - Strict separation between the **official graded attempt** and **post-release practice mode** (practice results never overwrite official grades).
  - Answer release workflows (automatic upon full class submission or early release by the lecturer) and formal **grade appeal & regrading** workflows.

### 2. AI & RAG Capabilities

- **Course-Scoped RAG Tutor**: Hybrid vector + keyword retrieval (Reciprocal Rank Fusion) over indexed PDF materials with backend-verified page citations.
- **Safety & Academic Integrity Guardrails**: Input/output policy checks that block prompt injection and redirect assignment-solving requests from students into step-by-step hints.
- **AI Lesson Explanations**: Generates page-by-page study explanations (_Main Idea / Example / Summary_) reviewed and published by lecturers.
- **Automated Study Aids**:
  - **Flashcards** with spaced repetition scheduling (`1 / 3 / 7 / 14 / 30` days).
  - **Class FAQ** synthesized from anonymized student knowledge gaps.
- **AI Teaching Assistance**:
  - **Essay Grading Suggestions** using LLM evaluation or keyword-rubric matching.
  - **AI Question Generation** for practice sets and lecturer question banks.
  - **In-Class Insights** summarizing common wrong answers and anonymized student questions into discussion prompts and class activities.
  - **Mistake Explanation** helping students understand wrong answers after answer release.
- **Graceful Fallbacks**: Built-in rule-based and keyword-extractive modes ensure core tutoring, practice, and rubric grading remain functional even without external LLM API keys.

### 3. Role-Based Workspaces

- **Student (`sinh-vien`)**: Enrolled courses, self-study reader, AI tutor, spaced-repetition flashcards, FAQ, practice quizzes, live classroom polls, assignments, appeals, gradebook, reference materials, and image-supported feedback.
- **Lecturer (`giang-vien`)**: Class & lesson management, encrypted PDF/video material versioning, question bank (Excel/CSV import), AI study tool authoring & approval, assignment creation & grading, live polling host, learning analytics & class insights, Excel gradebook export, appeal handling, and AI Agent Connections management.
- **Course Leader (`truong-nhom-hp`)**: Material standardization workflow (`M0`–`M3`), cross-class quality comparison, revision requests to lecturers, shared material repository, and MCP agent connection.
- **Dean (`truong-khoa`)**: Faculty-wide overview, course/class progress and grade drill-down, and early-warning student alerts.
- **Administrator (`admin`)**: Bulk user account import & class enrollment via Excel (`.xlsx`), role assignment, account activation/password reset, course/class management, and automated 24-hour deadline reminders (in-app & SMTP email).

### 4. External AI Agent Integration (MCP + OAuth 2.1)

- Connects **Claude**, **ChatGPT**, and **Gemini** to a lecturer's assigned classes via OAuth 2.1 (Dynamic Client Registration, PKCE S256, signed access tokens, and rotating refresh tokens persisted in the backend).
- Fine-grained permission scopes:
  - `lms:read` — List assigned classes and lessons.
  - `lms:draft` — Create unpublished lesson drafts, unapproved quiz questions, and assignment drafts.
  - `lms:publish` — Publish lessons and assignments upon explicit lecturer confirmation.
  - `lms:students` — Read class rosters and published assignment grades (with audit logging).
- Built-in connection management page for viewing active AI app grants and revoking access at any time.

### 5. Security & Data Protection

- Stateless JWT authentication and BCrypt password hashing.
- **AES-256-GCM** encryption for sensitive user fields (with HMAC-SHA256 blind indexing) and chunked encryption for uploaded PDF/video materials.
- Backend-enforced class and role isolation across all APIs (hiding classmate identities, unapproved content, and unreleased answer keys).

## License

Developed for academic purposes (Advanced Application Development - VJU).
