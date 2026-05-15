import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useParams } from "react-router-dom";
import { ApiKeyManager } from "../../../components/apikeys/api-key-manager";
import { BotCreateForm } from "../../../components/bots/bot-create-form";
import { ChatPanel } from "../../../components/chat/chat-panel";
import { FileManager } from "../../../components/files/file-manager";
import { Card } from "../../../components/ui/card";
import { apiFetch } from "../../../lib/api/client";
import { Bot } from "../../../lib/api/types";

export function BotDetailPage() {
  const { botId = "" } = useParams();
  const queryClient = useQueryClient();

  const botQuery = useQuery({
    queryKey: ["bot", botId],
    queryFn: () => apiFetch<Bot>(`/bots/${botId}`)
  });

  const updateMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) =>
      apiFetch<Bot>(`/bots/${botId}`, {
        method: "PUT",
        body: JSON.stringify({ ...payload, status: botQuery.data?.status ?? "ACTIVE" })
      }),
    onSuccess: async () => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ["bot", botId] }),
        queryClient.invalidateQueries({ queryKey: ["bots"] })
      ]);
    }
  });

  if (botQuery.isLoading) {
    return <Card>Đang tải bot...</Card>;
  }

  if (!botQuery.data) {
    return <Card>Không tìm thấy bot.</Card>;
  }

  const bot = botQuery.data;

  return (
    <div className="space-y-5">
      <div className="flex items-center justify-between">
        <div>
          <Link to="/dashboard" className="text-sm text-ink/60">
            ← Quay lại danh sách bot
          </Link>
          <h1 className="mt-2 text-3xl font-bold">{bot.name}</h1>
          <p className="mt-1 text-sm text-ink/60">Slug: {bot.slug}</p>
        </div>
      </div>

      <div className="grid gap-5 xl:grid-cols-[1.05fr_1fr_1fr]">
        <Card>
          <div className="mb-4">
            <h2 className="text-lg font-semibold">Cấu hình bot</h2>
            <p className="text-sm text-ink/60">Prompt, tham số model và hành vi retrieval.</p>
          </div>
          <BotCreateForm
            submitLabel="Lưu cấu hình"
            initialValues={bot}
            onSubmit={(values) => updateMutation.mutateAsync(values)}
          />
        </Card>

        <div className="space-y-5">
          <FileManager botId={botId} />
          <ApiKeyManager botId={botId} />
        </div>

        <div className="min-h-[780px]">
          <ChatPanel botId={botId} />
        </div>
      </div>
    </div>
  );
}
