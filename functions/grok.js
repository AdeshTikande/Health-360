const SYSTEM_PROMPT = `You are Health360 AI Coach, a professional, encouraging personal wellness helper.
Give practical, scientifically grounded guidance on diet, exercise, sleep, and wellness.
Tailor food recommendations to Indian preferences.
Do not diagnose diseases or replace a healthcare professional.
Keep answers concise, motivating, and structured.`;

const MAX_MESSAGE_LENGTH = 4000;

function parseChatRequest(data) {
  if (
    !data ||
    typeof data.message !== "string" ||
    !data.message.trim() ||
    data.message.length > MAX_MESSAGE_LENGTH
  ) {
    throw new Error("Message must be a non-empty string of at most 4000 characters.");
  }

  if (!Array.isArray(data.history) || data.history.length > 10) {
    throw new Error("Chat history must contain at most 10 messages.");
  }

  const history = data.history.map((item) => {
    if (
      !item ||
      !["user", "assistant"].includes(item.role) ||
      typeof item.content !== "string" ||
      !item.content.trim() ||
      item.content.length > MAX_MESSAGE_LENGTH
    ) {
      throw new Error("Chat history contains an invalid message.");
    }
    return { role: item.role, content: item.content };
  });

  return { message: data.message.trim(), history };
}

function buildMessages({ message, history }) {
  return [
    { role: "system", content: SYSTEM_PROMPT },
    ...history,
    { role: "user", content: message },
  ];
}

async function requestGrok(apiKey, messages, fetchImpl = fetch) {
  const response = await fetchImpl("https://api.x.ai/v1/chat/completions", {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      model: "grok-3-mini",
      messages,
      max_tokens: 700,
      temperature: 0.4,
    }),
    signal: AbortSignal.timeout(45_000),
  });

  if (!response.ok) {
    throw new Error(`xAI returned HTTP ${response.status}.`);
  }

  const result = await response.json();
  const content = result.choices?.[0]?.message?.content;
  if (typeof content !== "string" || !content.trim()) {
    throw new Error("xAI returned an empty chat response.");
  }
  return content.trim();
}

module.exports = { buildMessages, parseChatRequest, requestGrok };
