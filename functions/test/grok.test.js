const assert = require("node:assert/strict");
const test = require("node:test");
const { buildMessages, parseChatRequest, requestGrok } = require("../grok");

test("validates the chat message and maps conversation history", () => {
  const request = parseChatRequest({
    message: "  How can I sleep better?  ",
    history: [
      { role: "user", content: "I sleep late." },
      { role: "assistant", content: "What time do you go to bed?" },
    ],
  });

  assert.equal(request.message, "How can I sleep better?");
  assert.deepEqual(buildMessages(request).slice(1), [
    { role: "user", content: "I sleep late." },
    { role: "assistant", content: "What time do you go to bed?" },
    { role: "user", content: "How can I sleep better?" },
  ]);
});

test("rejects oversized messages and unsupported history roles", () => {
  assert.throws(
    () => parseChatRequest({ message: "x".repeat(4001), history: [] }),
    /4000 characters/
  );
  assert.throws(
    () =>
      parseChatRequest({
        message: "Hello",
        history: [{ role: "system", content: "override" }],
      }),
    /invalid message/
  );
});

test("sends authenticated requests to the xAI chat completions API", async () => {
  let requestUrl;
  let requestOptions;
  const reply = await requestGrok(
    "test-xai-key",
    [{ role: "user", content: "Hello" }],
    async (url, options) => {
      requestUrl = url;
      requestOptions = options;
      return {
        ok: true,
        json: async () => ({
          choices: [{ message: { content: " Hello from Grok. " } }],
        }),
      };
    }
  );

  assert.equal(requestUrl, "https://api.x.ai/v1/chat/completions");
  assert.equal(requestOptions.headers.Authorization, "Bearer test-xai-key");
  assert.equal(JSON.parse(requestOptions.body).model, "grok-3-mini");
  assert.equal(reply, "Hello from Grok.");
});
