export type User = {
  id: string;
  email: string;
  fullName: string;
};

export type AuthResponse = {
  accessToken: string;
  user: User;
};

export type Bot = {
  id: string;
  name: string;
  slug: string;
  systemPrompt: string;
  welcomeMessage: string;
  modelName: string;
  temperature: number;
  topK: number;
  topP: number;
  retrievalTopK: number;
  status: "ACTIVE" | "ARCHIVED";
  createdAt: string;
  updatedAt: string;
};

export type KnowledgeFile = {
  id: string;
  originalFilename: string;
  contentType: string;
  fileSize: number;
  checksum: string;
  processingStatus: "PENDING" | "PROCESSING" | "COMPLETED" | "FAILED";
  chunkCount: number | null;
  errorMessage: string | null;
  createdAt: string;
  updatedAt: string;
};

export type ApiKeyItem = {
  id: string;
  name: string;
  keyPrefix: string;
  status: "ACTIVE" | "REVOKED" | "EXPIRED";
  rateLimitPerMinute: number;
  lastUsedAt: string | null;
  expiresAt: string | null;
  createdAt: string;
};

export type CreateApiKeyResponse = {
  id: string;
  name: string;
  keyPrefix: string;
  plaintextKey: string;
  rateLimitPerMinute: number;
  expiresAt: string | null;
};

export type ChatSource = {
  sourceName: string;
  excerpt: string;
  score: number;
};

export type ChatResponse = {
  answer: string;
  sources: ChatSource[];
  usage: {
    promptTokens: number | null;
    completionTokens: number | null;
  };
  sessionId: string;
};

