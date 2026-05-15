import { Link, Outlet, useLocation } from "react-router-dom";
import { Card } from "../../components/ui/card";

export function AuthLayout() {
  const location = useLocation();
  const isLogin = location.pathname === "/login";

  return (
    <div className="flex min-h-screen items-center justify-center px-4 py-8">
      <Card className="grid max-w-5xl gap-6 overflow-hidden p-0 md:grid-cols-[1.1fr_0.9fr]">
        <div className="bg-ink p-8 text-white md:p-10">
          <div className="mb-10">
            <p className="text-sm uppercase tracking-[0.3em] text-white/60">SaaS RAG Workspace</p>
            <h1 className="mt-4 text-4xl font-bold leading-tight">Biến tài liệu thành bot có thể nhúng lên mọi ứng dụng.</h1>
          </div>
          <div className="space-y-3 text-sm text-white/75">
            <p>Upload PDF/DOC/DOCX, hệ thống tự chunk, embedding và truy xuất theo từng bot.</p>
            <p>Quản lý API key, kiểm soát rate limit và kiểm thử ngay trong dashboard.</p>
            <p>Triển khai bằng Docker Compose, phù hợp VPS production đơn giản.</p>
          </div>
        </div>
        <div className="p-6 md:p-8">
          <div className="mb-6 flex gap-2 rounded-2xl bg-fog p-1 text-sm">
            <Link className={`flex-1 rounded-xl px-4 py-2 text-center ${isLogin ? "bg-white font-semibold" : ""}`} to="/login">
              Đăng nhập
            </Link>
            <Link className={`flex-1 rounded-xl px-4 py-2 text-center ${!isLogin ? "bg-white font-semibold" : ""}`} to="/register">
              Đăng ký
            </Link>
          </div>
          <Outlet />
        </div>
      </Card>
    </div>
  );
}

