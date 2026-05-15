import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { BotCreateForm } from "../../../components/bots/bot-create-form";
import { Badge } from "../../../components/ui/badge";
import { Card } from "../../../components/ui/card";
import { apiFetch } from "../../../lib/api/client";
import { Bot } from "../../../lib/api/types";

export function BotsPage() {
  const [showForm, setShowForm] = useState(false);
  const queryClient = useQueryClient();

  const botsQuery = useQuery({
    queryKey: ["bots"],
    queryFn: () => apiFetch<Bot[]>("/bots")
  });

  const createMutation = useMutation({
    mutationFn: (values: Record<string, unknown>) =>
      apiFetch<Bot>("/bots", {
        method: "POST",
        body: JSON.stringify(values)
      }),
    onSuccess: async () => {
      setShowForm(false);
      await queryClient.invalidateQueries({ queryKey: ["bots"] });
    }
  });

  return (
    <div className="space-y-6">
      <Card className="flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
        <div>
          <p className="text-sm uppercase tracking-[0.25em] text-ink/55">Workspace</p>
          <h1 className="mt-2 text-3xl font-bold">Danh sách bot</h1>
          <p className="mt-2 max-w-2xl text-sm text-ink/60">
            Tạo bot mới, cấu hình prompt và nạp dữ liệu để xuất bản qua API key.
          </p>
        </div>
        <button
          className="rounded-2xl bg-ink px-5 py-3 text-sm font-semibold text-white"
          onClick={() => setShowForm((value) => !value)}
        >
          {showForm ? "Đóng form" : "Tạo bot mới"}
        </button>
      </Card>

      {showForm && (
        <Card>
          <BotCreateForm submitLabel="Tạo bot" onSubmit={(values) => createMutation.mutateAsync(values)} />
        </Card>
      )}

      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        {botsQuery.data?.map((bot) => (
          <Link key={bot.id} to={`/dashboard/bots/${bot.id}`}>
            <Card className="h-full transition hover:-translate-y-1">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h3 className="text-xl font-semibold">{bot.name}</h3>
                  <p className="mt-1 text-sm text-ink/60">Slug: {bot.slug}</p>
                </div>
                <Badge>{bot.status}</Badge>
              </div>
              <p className="mt-4 max-h-24 overflow-hidden text-sm text-ink/70">{bot.systemPrompt}</p>
              <div className="mt-4 text-xs text-ink/55">Model: {bot.modelName}</div>
            </Card>
          </Link>
        ))}
      </div>

      {!botsQuery.data?.length && <Card>Chưa có bot nào. Tạo bot đầu tiên để bắt đầu.</Card>}
    </div>
  );
}
