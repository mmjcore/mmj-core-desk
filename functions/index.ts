import { onCall, HttpsError } from "firebase-functions/v2/https";
import { defineSecret } from "firebase-functions/params";
import { GoogleGenAI } from "@google/genai";

// Reference Cloud Functions v2 endpoint for optional web/external clients.
// The native Android app calls Gemini directly via Firebase AI Logic + App Check
// with zero client-side API keys.
const geminiApiKey = defineSecret("GEMINI_API_KEY");

interface AiDraftRequest {
  moduleType: "DOC" | "SHEET" | "SLIDE";
  prompt: string;
  contextSnippet?: string;
}

export const aiDraft = onCall<AiDraftRequest>(
  { secrets: [geminiApiKey], cors: true },
  async (request) => {
    const { moduleType, prompt, contextSnippet } = request.data || {};
    if (!prompt || typeof prompt !== "string" || prompt.trim().length === 0) {
      throw new HttpsError("invalid-argument", "Prompt text is required.");
    }

    const apiKey = geminiApiKey.value() || process.env.GEMINI_API_KEY;
    if (!apiKey) {
      throw new HttpsError("failed-precondition", "GEMINI_API_KEY secret is not configured.");
    }

    const ai = new GoogleGenAI({ apiKey });
    const systemInstruction =
      "You are Assistant inside MMJ Core Desk 27. Provide concise, ready-to-use output for Docs prose, Sheets formulas (SUM, AVERAGE, COUNT, MIN, MAX, arithmetic), or Slides outlines.";

    const combinedPrompt = [
      `Module: ${moduleType || "DOC"}`,
      contextSnippet ? `Context:\n${contextSnippet.slice(0, 4000)}` : "",
      `User Request:\n${prompt.trim()}`,
    ]
      .filter(Boolean)
      .join("\n\n");

    const response = await ai.models.generateContent({
      model: "gemini-2.5-flash",
      contents: combinedPrompt,
      config: { systemInstruction },
    });

    return {
      text: response.text ?? "",
    };
  }
);
