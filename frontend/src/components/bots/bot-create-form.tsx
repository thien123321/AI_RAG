import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { Button } from "../ui/button";
import { Input } from "../ui/input";
import { Textarea } from "../ui/textarea";

const schema = z.object({
  name: z.string().min(2, "Tên bot quá ngắn"),
  systemPrompt: z.string().min(10, "System prompt quá ngắn"),
  welcomeMessage: z.string().min(3, "Welcome message quá ngắn"),
  modelName: z.string().min(3),
  temperature: z.coerce.number().min(0).max(2),
  topK: z.coerce.number().int().min(1).max(100),
  topP: z.coerce.number().min(0).max(1),
  retrievalTopK: z.coerce.number().int().min(1).max(20)
});

export type BotFormValues = z.infer<typeof schema>;

const defaults: BotFormValues = {
  name: "",
  systemPrompt: "Bạn là trợ lý AI trả lời dựa trên dữ liệu đã upload.",
  welcomeMessage: "Xin chào, tôi có thể giúp gì cho bạn?",
  modelName: "nvidia/llama-3.1-nemotron-nano-8b-v1",
  temperature: 0.4,
  topK: 20,
  topP: 0.95,
  retrievalTopK: 4
};

export function BotCreateForm({
  initialValues,
  submitLabel,
  onSubmit
}: {
  initialValues?: Partial<BotFormValues>;
  submitLabel: string;
  onSubmit: (values: BotFormValues) => Promise<unknown>;
}) {
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
    setError
  } = useForm<BotFormValues>({
    resolver: zodResolver(schema),
    values: { ...defaults, ...initialValues }
  });

  return (
    <form
      className="space-y-4"
      onSubmit={handleSubmit(async (values) => {
        try {
          await onSubmit(values);
        } catch (error) {
          setError("root", { message: error instanceof Error ? error.message : "Không thể lưu bot" });
        }
      })}
    >
      <div>
        <label className="mb-2 block text-sm font-medium">Tên bot</label>
        <Input {...register("name")} />
        {errors.name && <p className="mt-1 text-xs text-clay">{errors.name.message}</p>}
      </div>
      <div>
        <label className="mb-2 block text-sm font-medium">System prompt</label>
        <Textarea rows={8} {...register("systemPrompt")} />
        {errors.systemPrompt && <p className="mt-1 text-xs text-clay">{errors.systemPrompt.message}</p>}
      </div>
      <div>
        <label className="mb-2 block text-sm font-medium">Welcome message</label>
        <Textarea rows={3} {...register("welcomeMessage")} />
      </div>
      <div className="grid gap-3 sm:grid-cols-2">
        <div>
          <label className="mb-2 block text-sm font-medium">Model</label>
          <Input {...register("modelName")} />
        </div>
        <div>
          <label className="mb-2 block text-sm font-medium">Temperature</label>
          <Input type="number" step="0.1" {...register("temperature")} />
        </div>
        <div>
          <label className="mb-2 block text-sm font-medium">Top K</label>
          <Input type="number" {...register("topK")} />
        </div>
        <div>
          <label className="mb-2 block text-sm font-medium">Top P</label>
          <Input type="number" step="0.05" {...register("topP")} />
        </div>
        <div>
          <label className="mb-2 block text-sm font-medium">Retrieval Top K</label>
          <Input type="number" {...register("retrievalTopK")} />
        </div>
      </div>
      {errors.root && <p className="text-sm text-clay">{errors.root.message}</p>}
      <Button className="w-full" disabled={isSubmitting}>
        {isSubmitting ? "Đang lưu..." : submitLabel}
      </Button>
    </form>
  );
}
