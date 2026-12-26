// Reference client-side wrapper for optional Capacitor/React builds calling
// the hardened Firebase Cloud Function v2 (`aiDraft`).
// Contains zero hardcoded API keys. Sanitizes outputs with DOMPurify and
// enforces strict HTTPS allowlist checks for external links.

import DOMPurify from "dompurify";
import { httpsCallable } from "firebase/functions";
import type { Functions } from "firebase/functions";

export type DeskModuleType = "DOC" | "SHEET" | "SLIDE";
export type AssistantTask = "draft" | "rewrite" | "summarize" | "formula" | "outline";

export interface AiDraftPayload {
  moduleType: DeskModuleType;
  task?: AssistantTask;
  prompt: string;
  contextSnippet?: string;
}

export interface AiDraftResult {
  text: string;
  error?: string;
}

const ALLOWED_RELEASE_HOSTS = new Set(["github.com", "objects.githubusercontent.com"]);

export function sanitizeHtmlContent(dirty: string): string {
  return DOMPurify.sanitize(dirty, {
    USE_PROFILES: { html: true },
    FORBID_TAGS: ["script", "style", "iframe", "object", "embed", "form"],
    FORBID_ATTR: ["onerror", "onload", "onclick", "onmouseover"],
  });
}

export function sanitizePlainText(input: string, maxLength = 4000): string {
  return DOMPurify.sanitize(input, { ALLOWED_TAGS: [], ALLOWED_ATTR: [] }).trim().slice(0, maxLength);
}

export function isAllowedGitHubDownloadUrl(rawUrl: string): boolean {
  try {
    const parsed = new URL(rawUrl);
    return (
      parsed.protocol === "https:" &&
      parsed.username === "" &&
      parsed.password === "" &&
      parsed.port === "" &&
      ALLOWED_RELEASE_HOSTS.has(parsed.hostname.toLowerCase())
    );
  } catch {
    return false;
  }
}

export async function requestAiDraft(
  functions: Functions,
  payload: AiDraftPayload
): Promise<AiDraftResult> {
  if (typeof navigator !== "undefined" && !navigator.onLine) {
    return {
      text: "",
      error: "You are offline. Your files remain saved locally — reconnect to use Assistant.",
    };
  }

  const trimmedPrompt = payload.prompt.trim().slice(0, 2000);
  if (!trimmedPrompt) {
    return { text: "", error: "Please enter a prompt for Assistant." };
  }

  try {
    const callDraft = httpsCallable<AiDraftPayload, { text: string }>(functions, "aiDraft");
    const response = await callDraft({
      moduleType: payload.moduleType,
      task: payload.task ?? "draft",
      prompt: trimmedPrompt,
      contextSnippet: payload.contextSnippet?.slice(0, 4000),
    });
    return { text: sanitizePlainText(response.data?.text ?? "", 16000) };
  } catch {
    return {
      text: "",
      error: "Assistant could not complete the request right now. Please try again.",
    };
  }
}
