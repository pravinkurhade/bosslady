import { defineEval } from "@grok/agent-sdk/evals";

export default defineEval({
  tags: ["smoke"],
  description: "Android facts tool returns Boss Lady package id.",
  async test(t) {
    await t.send(
      'Call boss_lady_android_facts with topic "overview" and summarize the package id.',
    );
    t.succeeded();
    t.calledTool("boss_lady_android_facts");
  },
});
