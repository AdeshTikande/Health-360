const { setGlobalOptions } = require("firebase-functions/v2");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { logger } = require("firebase-functions");
const { buildMessages, parseChatRequest, requestGrok } = require("./grok");

const xaiApiKey = defineSecret("XAI_API_KEY");

setGlobalOptions({
  region: "us-central1",
  maxInstances: 3,
});

exports.chatWithGrok = onCall(
  {
    secrets: [xaiApiKey],
    timeoutSeconds: 60,
  },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Sign in to use AI chat.");
    }

    let chatRequest;
    try {
      chatRequest = parseChatRequest(request.data);
    } catch (error) {
      throw new HttpsError("invalid-argument", error.message);
    }

    try {
      const response = await requestGrok(
        xaiApiKey.value(),
        buildMessages(chatRequest)
      );
      return { response };
    } catch (error) {
      logger.error("Grok chat request failed", { error: error.message });
      throw new HttpsError(
        "unavailable",
        "Grok is temporarily unavailable. Please try again."
      );
    }
  }
);
