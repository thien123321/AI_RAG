import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { apiFetch } from "../../lib/api/client";
import { KnowledgeFile } from "../../lib/api/types";
import { Badge } from "../ui/badge";
import { Button } from "../ui/button";
import { Card } from "../ui/card";

export function FileManager({ botId }: { botId: string }) {
  const queryClient = useQueryClient();
  const [uploadError, setUploadError] = useState<string | null>(null);

  const filesQuery = useQuery({
    queryKey: ["files", botId],
    queryFn: () => apiFetch<KnowledgeFile[]>(`/bots/${botId}/files`),
    refetchInterval: (query) =>
      query.state.data?.some((file) => file.processingStatus === "PENDING" || file.processingStatus === "PROCESSING") ? 3000 : false
  });

  const uploadMutation = useMutation({
    mutationFn: async (file: File) => {
      const formData = new FormData();
      formData.append("file", file);
      return apiFetch(`/bots/${botId}/files`, {
        method: "POST",
        body: formData
      });
    },
    onSuccess: async () => {
      setUploadError(null);
      await queryClient.invalidateQueries({ queryKey: ["files", botId] });
    }
  });

  const deleteMutation = useMutation({
    mutationFn: (fileId: string) => apiFetch<void>(`/bots/${botId}/files/${fileId}`, { method: "DELETE" }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["files", botId] });
    }
  });

  const retryMutation = useMutation({
    mutationFn: (fileId: string) => apiFetch(`/bots/${botId}/files/${fileId}/retry`, { method: "POST" }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["files", botId] });
    }
  });

  return (
    <Card className="space-y-4">
      <div className="flex items-center justify-between">
        <div>
          <h3 className="text-lg font-semibold">Knowledge Base</h3>
          <p className="text-sm text-ink/60">Upload PDF, DOC, DOCX va theo doi tien trinh ingestion.</p>
        </div>
        <label className="cursor-pointer rounded-xl bg-ink px-4 py-2 text-sm font-semibold text-white">
          Upload
          <input
            className="hidden"
            type="file"
            accept=".pdf,.doc,.docx"
            onChange={async (event) => {
              const file = event.target.files?.[0];
              if (!file) return;
              try {
                await uploadMutation.mutateAsync(file);
              } catch (error) {
                setUploadError(error instanceof Error ? error.message : "Upload that bai");
              } finally {
                event.target.value = "";
              }
            }}
          />
        </label>
      </div>
      {uploadError && <p className="text-sm text-clay">{uploadError}</p>}
      <div className="space-y-3">
        {filesQuery.data?.map((file) => (
          <div key={file.id} className="rounded-2xl border border-black/8 bg-white/70 p-4">
            <div className="flex items-start justify-between gap-3">
              <div>
                <div className="font-medium">{file.originalFilename}</div>
                <div className="mt-1 text-xs text-ink/60">
                  {(file.fileSize / 1024).toFixed(1)} KB • {file.contentType}
                </div>
              </div>
              <Badge>{file.processingStatus}</Badge>
            </div>
            <div className="mt-3 text-xs text-ink/65">
              Chunks: {file.chunkCount ?? "-"}
              {file.errorMessage ? ` • Loi: ${file.errorMessage}` : ""}
            </div>
            <div className="mt-3 flex gap-2">
              {file.processingStatus === "FAILED" && (
                <Button variant="secondary" onClick={() => retryMutation.mutate(file.id)}>
                  Retry
                </Button>
              )}
              <Button variant="danger" onClick={() => deleteMutation.mutate(file.id)}>
                Xoa
              </Button>
            </div>
          </div>
        ))}
        {!filesQuery.data?.length && <p className="text-sm text-ink/60">Chua co tai lieu nao.</p>}
      </div>
    </Card>
  );
}
