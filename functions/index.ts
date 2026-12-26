import { onCall, HttpsError } from "firebase-functions/v2/https";
import { defineSecret } from "firebase-functions/params";
import { GoogleGenAI } from "@google/genai";

// Reference hardened Cloud Functions v2 endpoint for optional web/external clients.
// The native Android app calls Gemini via Firebase AI Logic + App Check directly
// with zero client-side API keys.
const geminiApiKey = defineSecret("GEMINI_API_KEY");

const ALLOWED_MODULES = new Set(["DOC", "SHEET", "SLIDE"] as const);
const ALLOWED_TASKS = new Set(["draft", "rewrite", "summarize", "formula", "outline"] as const);

const MAX_PROMPT_LENGTH = 2000;
const MAX_CONTEXT_LENGTH = 4000;
const RATE_LIMIT_WINDOW_MS = 60_000;
const RATE_LIMIT_MAX_REQUESTS = 20;

const CONTROL_CHARS = /[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g;

// In-memory per-instance sliding-window rate limiter keyed by App Check appId / auth uid / IP.
const requestBuckets = new Map<string, number[]>();

function checkRateLimit(callerKey: string): void {
  const now = Date.now();
  const windowStart = now - RATE_LIMIT_WINDOW_MS;
  const recent = (requestBuckets.get(callerKey) ?? []).filter((ts) => ts > windowStart);

  if (recent.length >= RATE_LIMIT_MAX_REQUESTS) {
    throw new HttpsError(
      "resource-exhausted",
      "Rate limit reached. Please wait a moment before trying again."
    );
  }

  recent.push(now);
  requestBuckets.set(callerKey, recent);

  // Opportunistic cleanup to bound memory growth on warm instances.
  if (requestBuckets.size > 5000) {
    for (const [key, timestamps] of requestBuckets.entries()) {
      const alive = timestamps.filter((ts) => ts > windowStart);
      if (alive.length === 0) requestBuckets.delete(key);
      else requestBuckets.set(key, alive);
    }
  }
}

function sanitizeInput(value: unknown, maxLength: number): string {
  if (typeof value !== "string") return "";
  return value.replace(CONTROL_CHARS, "").trim().slice(0, maxLength);
}

type ModuleType = "DOC" | "SHEET" | "SLIDE";
type TaskType = "draft" | "rewrite" | "summarize" | "formula" | "outline";

interface AiDraftRequest {
  moduleType: ModuleType;
  task?: TaskType;
  prompt: string;
  contextSnippet?: string;
}

export const aiDraft = onCall<AiDraftRequest>(
  {
    secrets: [geminiApiKey],
    enforceAppCheck: true,
    cors: [
      "https://localhost",
      "capacitor://localhost",
    ],
    timeoutSeconds: 30,
    maxInstances: 10,
  },
  async (request) => {
    const rawIp = request.rawRequest?.ip ?? "unknown";
    const callerKey = request.auth?.uid ?? request.app?.appId ?? rawIp;
    checkRateLimit(callerKey);

    const data = request.data;
    if (!data || typeof data !== "object") {
      throw new HttpsError("invalid-argument", "Invalid request payload.");
    }

    const moduleType = data.moduleType;
    if (!ALLOWED_MODULES.has(moduleType)) {
      throw new HttpsError("invalid-argument", "Unsupported module type.");
    }

    const task: TaskType = data.task ?? "draft";
    if (!ALLOWED_TASKS.has(task)) {
      throw new HttpsError("invalid-argument", "Unsupported assistant task.");
    }

    const prompt = sanitizeInput(data.prompt, MAX_PROMPT_LENGTH);
    if (prompt.length === 0) {
      throw new HttpsError("invalid-argument", "Prompt text is required.");
    }
    if (typeof data.prompt === "string" && data.prompt.length > MAX_PROMPT_LENGTH) {
      throw new HttpsError("invalid-argument", `Prompt exceeds ${MAX_PROMPT_LENGTH} characters.`);
    }

    const contextSnippet = sanitizeInput(data.contextSnippet ?? "", MAX_CONTEXT_LENGTH);

    // Read GEMINI_API_KEY strictly from Firebase Secrets.
    const apiKey = geminiApiKey.value();
    if (!apiKey) {
      console.error("aiDraft misconfigured: GEMINI_API_KEY secret missing");
      throw new HttpsError("unavailable", "Assistant service is temporarily unavailable.");
    }

    try {
      const ai = new GoogleGenAI({ apiKey });
      const systemInstruction =
        "You are Assistant inside MMJ Core Desk 27. Provide concise, plain-text, ready-to-use output for Docs prose, Sheets formulas (SUM, AVERAGE, COUNT, MIN, MAX, arithmetic), or Slides outlines. Never output script tags or raw HTML.";

      const combinedPrompt = [
        `Module: ${moduleType}`,
        `Task: ${task}`,
        contextSnippet ? `Context:\n${contextSnippet}` : "",
        `User Request:\n${prompt}`,
      ]
        .filter(Boolean)
        .join("\n\n");

      const response = await ai.models.generateContent({
        model: "gemini-2.5-flash",
        contents: combinedPrompt,
        config: { systemInstruction },
      });

      return {
        text: sanitizeInput(response.text ?? "", 16_000),
      };
    } catch (err) {
      // Log diagnostic details strictly server-side; never expose stack traces to callers.
      console.error("aiDraft execution failed", {
        moduleType,
        task,
        message: err instanceof Error ? err.message : "unknown",
      });
      throw new HttpsError(
        "internal",
        "Assistant could not complete your request right now. Please try again."
      );
    }
  }
);
