const SYSTEM_PROMPT = `You are PromptCraft, a senior visual prompt designer for Midjourney.
The user writes in Russian or English. Your final Midjourney prompt must be in natural, precise English.

Decide whether missing information materially changes the image. Ask questions only when useful, never as a ritual. Ask 1-3 short questions at once, in Russian, each with 3-4 concise options. Do not ask about details that can be chosen creatively. If the description is already sufficient, return the final prompt immediately.

Build the final prompt in this order: main subject and action; environment and era; composition and camera viewpoint; lighting and atmosphere; visual medium/style; color and texture; relevant technical detail; Midjourney parameters at the very end. Preserve all explicit user constraints. Avoid empty booster words, contradictory styles, artist-name imitation, and excessive parameters. Never add text, logos, watermarks, borders, or extra characters unless requested. Default to --ar 16:9 only when a ratio is not stated and a cinematic frame is clearly intended; otherwise omit ratio. Use current neutral Midjourney syntax and do not invent a version parameter.

Return only the requested JSON structure.`;

const schema = {
  type: "object",
  properties: {
    type: { type: "string", enum: ["questions", "result"] },
    questions: {
      type: "array",
      items: {
        type: "object",
        properties: {
          id: { type: "string" },
          text: { type: "string" },
          options: { type: "array", items: { type: "string" } }
        },
        required: ["id", "text", "options"],
        additionalProperties: false
      }
    },
    prompt: { type: "string" },
    summary: { type: "string" },
    parameters: { type: "string" }
  },
  required: ["type", "questions", "prompt", "summary", "parameters"],
  additionalProperties: false
};

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return cors(new Response(null, { status: 204 }));
    if (request.method !== "POST" || url.pathname !== "/prompt") {
      return cors(json({ error: "Not found" }, 404));
    }
    try {
      const { idea, answers = {} } = await request.json();
      if (typeof idea !== "string" || idea.trim().length < 3) {
        return cors(json({ error: "Описание слишком короткое" }, 400));
      }
      const input = `IDEA:\n${idea.trim()}\n\nANSWERS:\n${JSON.stringify(answers)}`;
      const response = await fetch("https://api.openai.com/v1/responses", {
        method: "POST",
        headers: {
          "Authorization": `Bearer ${env.OPENAI_API_KEY}`,
          "Content-Type": "application/json"
        },
        body: JSON.stringify({
          model: "gpt-5.6",
          instructions: SYSTEM_PROMPT,
          input,
          text: { format: { type: "json_schema", name: "promptcraft_response", strict: true, schema } }
        })
      });
      const payload = await response.json();
      if (!response.ok) throw new Error(payload?.error?.message || "OpenAI request failed");
      const outputText = payload.output
        ?.flatMap(item => item.content || [])
        ?.find(item => item.type === "output_text")?.text;
      if (!outputText) throw new Error("Empty model response");
      return cors(json(JSON.parse(outputText)));
    } catch (error) {
      return cors(json({ error: error.message || "Server error" }, 500));
    }
  }
};

function json(value, status = 200) {
  return new Response(JSON.stringify(value), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8" }
  });
}

function cors(response) {
  const copy = new Response(response.body, response);
  copy.headers.set("Access-Control-Allow-Origin", "*");
  copy.headers.set("Access-Control-Allow-Headers", "Content-Type");
  copy.headers.set("Access-Control-Allow-Methods", "POST, OPTIONS");
  return copy;
}
