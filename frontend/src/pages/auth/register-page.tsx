import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { useNavigate } from "react-router-dom";
import { z } from "zod";
import { Button } from "../../components/ui/button";
import { Input } from "../../components/ui/input";
import { useAuth } from "../../lib/auth/auth-context";

const schema = z.object({
  fullName: z.string().min(2, "Họ tên quá ngắn"),
  email: z.string().email("Email không hợp lệ"),
  password: z.string().min(8, "Mật khẩu tối thiểu 8 ký tự")
});

type FormValues = z.infer<typeof schema>;

export function RegisterPage() {
  const navigate = useNavigate();
  const { register: registerUser } = useAuth();
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
    setError
  } = useForm<FormValues>({ resolver: zodResolver(schema) });

  return (
    <form
      className="space-y-4"
      onSubmit={handleSubmit(async (values) => {
        try {
          await registerUser(values.email, values.password, values.fullName);
          navigate("/dashboard");
        } catch (error) {
          setError("root", { message: error instanceof Error ? error.message : "Đăng ký thất bại" });
        }
      })}
    >
      <div>
        <label className="mb-2 block text-sm font-medium">Họ và tên</label>
        <Input {...register("fullName")} placeholder="Nguyen Van A" />
        {errors.fullName && <p className="mt-1 text-xs text-clay">{errors.fullName.message}</p>}
      </div>
      <div>
        <label className="mb-2 block text-sm font-medium">Email</label>
        <Input {...register("email")} placeholder="you@example.com" />
        {errors.email && <p className="mt-1 text-xs text-clay">{errors.email.message}</p>}
      </div>
      <div>
        <label className="mb-2 block text-sm font-medium">Mật khẩu</label>
        <Input type="password" {...register("password")} placeholder="********" />
        {errors.password && <p className="mt-1 text-xs text-clay">{errors.password.message}</p>}
      </div>
      {errors.root && <p className="text-sm text-clay">{errors.root.message}</p>}
      <Button disabled={isSubmitting} className="w-full">
        {isSubmitting ? "Đang tạo tài khoản..." : "Tạo tài khoản"}
      </Button>
    </form>
  );
}

