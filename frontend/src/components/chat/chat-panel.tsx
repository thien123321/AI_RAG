import { useState } from "react";
import { useMutation, useQuery } from "@tanstack/react-query";
import { apiFetch } from "../../lib/api/client";
import { ChatResponse, KnowledgeFile } from "../../lib/api/types";
import { Button } from "../ui/button";
import { Card } from "../ui/card";
import { Textarea } from "../ui/textarea";

export function ChatPanel({ botId }: { botId: string }) {
  const [message, setMessage] = useState("");
  const [messages, setMessages] = useState<Array<{ role: "user" | "assistant"; content: string }>>([]);

  const filesQuery = useQuery({
    queryKey: ["files", botId],
    queryFn: () => apiFetch<KnowledgeFile[]>(`/bots/${botId}/files`),
    refetchInterval: (query) =>
      query.state.data?.some((file) => file.processingStatus === "PENDING" || file.processingStatus === "PROCESSING") ? 3000 : false
  });

  const files = filesQuery.data ?? [];
  const hasCompletedFiles = files.some((file) => file.processingStatus === "COMPLETED");
  const hasProcessingFiles = files.some((file) => file.processingStatus === "PENDING" || file.processingStatus === "PROCESSING");

  const disabledReason = hasCompletedFiles
    ? null
    : hasProcessingFiles
      ? "Knowledge base dang xu ly. Hay cho toi khi file chuyen sang COMPLETED."
      : "Chua co tai lieu hoan tat. Hay upload hoac Retry mot file truoc khi chat.";

  const chatMutation = useMutation({
    mutationFn: () =>
      apiFetch<ChatResponse>(`/bots/${botId}/chat`, {
        method: "POST",
        body: JSON.stringify({ message, sessionId: null })
      }),
    onSuccess: (data) => {
      setMessages((current) => [...current, { role: "user", content: message }, { role: "assistant", content: data.answer }]);
      setMessage("");
    }
  });

  return (
    <Card className="flex h-full flex-col">
      <div className="mb-4">
        <h3 className="text-lg font-semibold">Chat thu nghiem</h3>
        <p className="text-sm text-ink/60">Goi cung orchestration voi public API de kiem thu chat luong RAG.</p>
      </div>
      <div className="mb-4 flex-1 space-y-3 overflow-auto rounded-2xl bg-fog/60 p-3">
        {messages.map((item, index) => (
          <div
            key={`${item.role}-${index}`}
            className={`rounded-2xl px-4 py-3 text-sm ${item.role === "user" ? "ml-8 bg-ink text-white" : "mr-8 bg-white"}`}
          >
            {item.content}
          </div>
        ))}
        {!messages.length && <p className="text-sm text-ink/55">Chua co cuoc hoi thoai nao.</p>}
      </div>
      <div className="space-y-3">
        <Textarea rows={4} value={message} onChange={(event) => setMessage(event.target.value)} placeholder="Nhap cau hoi de kiem thu..." />
        {disabledReason && <p className="text-sm text-ink/65">{disabledReason}</p>}
        {chatMutation.data?.sources?.length ? (
          <div className="rounded-2xl border border-black/8 bg-white/70 p-3">
            <div className="mb-2 text-sm font-semibold">Nguon truy xuat</div>
            <div className="space-y-2">
              {chatMutation.data.sources.map((source, index) => (
                <div key={`${source.sourceName}-${index}`} className="text-xs text-ink/70">
                  <span className="font-semibold">{source.sourceName}</span>: {source.excerpt}
                </div>
              ))}
            </div>
          </div>
        ) : null}
        {chatMutation.isError && <p className="text-sm text-clay">{(chatMutation.error as Error).message}</p>}
        <Button disabled={chatMutation.isPending || !message.trim() || Boolean(disabledReason)} onClick={() => chatMutation.mutate()}>
          {chatMutation.isPending ? "Dang tra loi..." : "Gui tin nhan"}
        </Button>
      </div>
    </Card>
  );
}
