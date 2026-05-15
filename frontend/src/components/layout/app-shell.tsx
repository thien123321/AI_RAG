import { Link, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../../lib/auth/auth-context";
import { Button } from "../ui/button";

export function AppShell() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  return (
    <div className="min-h-screen px-4 py-6 md:px-8">
      <div className="mx-auto flex max-w-7xl items-center justify-between rounded-3xl bg-white/65 px-5 py-4 shadow-panel backdrop-blur">
        <div>
          <Link to="/dashboard" className="text-lg font-bold text-ink">
            AI Bot Platform
          </Link>
          <p className="text-sm text-ink/60">Quản trị chatbot RAG đa tenant</p>
        </div>
        <div className="flex items-center gap-3">
          <div className="text-right text-sm">
            <div className="font-semibold">{user?.fullName}</div>
            <div className="text-ink/60">{user?.email}</div>
          </div>
          <Button
            variant="secondary"
            onClick={async () => {
              await logout();
              navigate("/login");
            }}
          >
            Đăng xuất
          </Button>
        </div>
      </div>
      <div className="mx-auto mt-6 max-w-7xl">
        <Outlet />
      </div>
    </div>
  );
}

