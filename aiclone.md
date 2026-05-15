Siêu Prompt Xây Dựng Nền Tảng AI Bot Platform 
Tiêu đề: Phát triển hệ thống SaaS AI Bot Platform sử dụng Java Spring Boot và React.

1. Tổng quan dự án:
Hãy đóng vai một chuyên gia Full-stack Architect. Tôi muốn xây dựng một nền tảng cho phép người dùng tạo Chatbot tùy chỉnh. Quy trình: Người dùng tạo Bot -> Upload tài liệu (PDF/Word) -> Hệ thống thực hiện RAG -> Cấp API Key để người dùng nhúng Bot vào ứng dụng khác.

2. Yêu cầu Công nghệ (Tech Stack):

Backend: Java 21, Spring Boot 3.x, Spring Security (Quản lý API Key/JWT).

AI Orchestration: LangChain4j (bắt buộc để xử lý RAG và kết nối LLM).

AI Model: Tích hợp Google Gemini API (Free tier) cho cả Chat và Embedding.

Database:

Relational: PostgreSQL (Lưu User, Bot Metadata, API Keys, Logs).

Vector DB: Qdrant hoặc Milvus (Lưu vector dữ liệu từ file).

Frontend: React.js, Tailwind CSS, Shadcn/UI (Giao diện hiện đại chuyên cho AI).

File Processing: Apache POI (Word), PDFBox (PDF).

3. Danh sách tác vụ chi tiết (Yêu cầu thực hiện):

Phần 1: Database Schema: Thiết kế các bảng: users, bots (config, prompt), knowledge_bases (file info), api_keys (token, status, rate limit), chat_history.

Phần 2: Multi-tenant RAG Engine:

Viết Service xử lý file: Cắt nhỏ (chunking) và Embedding.

Lưu vào Vector DB với thuộc tính metadata={"bot_id": "..."} để cách ly dữ liệu.

Xây dựng hàm Retrieval chỉ tìm kiếm trong phạm vi bot_id tương ứng.

Phần 3: Quản lý API Key:

Logic tạo API Key ngẫu nhiên và bảo mật.

Viết một Custom Filter trong Spring Security để xác thực request từ bên ngoài thông qua X-API-KEY header.

Phần 4: API Chat Endpoint: * Xây dựng API: POST /v1/chat.

Input: message, api_key.

Output: Response từ AI sau khi đã kết hợp dữ liệu từ Knowledge Base.

Phần 5: Frontend Dashboard:

Trang danh sách Bot.

Trang cấu hình Bot (Cột trái: Config Prompt; Cột giữa: Quản lý File; Cột phải: Chat thử nghiệm).

Giao diện quản lý API Key (Copy-paste key).

4. Nguyên tắc đầu ra (Output Rules):

Cung cấp cấu trúc thư viện (Project Structure) chuẩn cho cả FE và BE.

Viết code sạch (Clean Code), có comment giải thích các phần phức tạp.

Ưu tiên sử dụng mô hình Async (CompletableFuture) khi xử lý Embedding file để không làm treo server.

Đảm bảo tính bảo mật: Không để lộ thông tin bot này sang bot khác.