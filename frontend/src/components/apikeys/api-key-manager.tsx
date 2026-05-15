import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { apiFetch } from "../../lib/api/client";
import { ApiKeyItem, CreateApiKeyResponse } from "../../lib/api/types";
import { Badge } from "../ui/badge";
import { Button } from "../ui/button";
import { Card } from "../ui/card";
import { Input } from "../ui/input";

export function ApiKeyManager({ botId }: { botId: string }) {
  const queryClient = useQueryClient();
  const [name, setName] = useState("Production Key");
  const [rateLimitPerMinute, setRateLimitPerMinute] = useState(60);
  const [plaintextKey, setPlaintextKey] = useState<string | null>(null);

  const keysQuery = useQuery({
    queryKey: ["api-keys", botId],
    queryFn: () => apiFetch<ApiKeyItem[]>(`/bots/${botId}/api-keys`)
  });

  const createMutation = useMutation({
    mutationFn: () =>
      apiFetch<CreateApiKeyResponse>(`/bots/${botId}/api-keys`, {
        method: "POST",
        body: JSON.stringify({ name, rateLimitPerMinute, expiresAt: null })
      }),
    onSuccess: async (data) => {
      setPlaintextKey(data.plaintextKey);
      await queryClient.invalidateQueries({ queryKey: ["api-keys", botId] });
    }
  });

  const revokeMutation = useMutation({
    mutationFn: (keyId: string) => apiFetch<void>(`/bots/${botId}/api-keys/${keyId}/revoke`, { method: "POST" }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["api-keys", botId] });
    }
  });

  const rotateMutation = useMutation({
    mutationFn: (keyId: string) =>
      apiFetch<CreateApiKeyResponse>(`/bots/${botId}/api-keys/${keyId}/rotate`, { method: "POST" }),
    onSuccess: async (data) => {
      setPlaintextKey(data.plaintextKey);
      await queryClient.invalidateQueries({ queryKey: ["api-keys", botId] });
    }
  });

  return (
    <Card className="space-y-4">
      <div>
        <h3 className="text-lg font-semibold">API Keys</h3>
        <p className="text-sm text-ink/60">Tạo key cho app bên ngoài, copy đúng một lần sau khi sinh.</p>
      </div>
      <div className="grid gap-3 sm:grid-cols-[1fr_120px_auto]">
        <Input value={name} onChange={(event) => setName(event.target.value)} placeholder="Tên key" />
        <Input type="number" value={rateLimitPerMinute} onChange={(event) => setRateLimitPerMinute(Number(event.target.value))} />
        <Button onClick={() => createMutation.mutate()}>Tạo key</Button>
      </div>
      {plaintextKey && (
        <div className="rounded-2xl border border-moss/30 bg-moss/10 p-3 text-sm">
          <div className="mb-2 font-semibold">Plaintext API key</div>
          <div className="break-all rounded-xl bg-white px-3 py-2 font-mono text-xs">{plaintextKey}</div>
        </div>
      )}
      <div className="space-y-3">
        {keysQuery.data?.map((key) => (
          <div key={key.id} className="rounded-2xl border border-black/8 bg-white/70 p-4">
            <div className="flex items-start justify-between gap-3">
              <div>
                <div className="font-medium">{key.name}</div>
                <div className="mt-1 font-mono text-xs text-ink/65">Prefix: {key.keyPrefix}</div>
              </div>
              <Badge>{key.status}</Badge>
            </div>
            <div className="mt-2 text-xs text-ink/60">
              Rate limit: {key.rateLimitPerMinute}/phút • Last used: {key.lastUsedAt ?? "Chưa dùng"}
            </div>
            <div className="mt-3 flex gap-2">
              <Button variant="secondary" onClick={() => rotateMutation.mutate(key.id)}>
                Rotate
              </Button>
              <Button variant="danger" onClick={() => revokeMutation.mutate(key.id)}>
                Revoke
              </Button>
            </div>
          </div>
        ))}
      </div>
    </Card>
  );
}

