import { defineEval } from "@grok/agent-sdk/evals";

export default defineEval({
  tags: ["smoke"],
  description: "iOS facts tool returns that the repo is Android-only today.",
  async test(t) {
    await t.send(
      'Call boss_lady_ios_facts with topic "overview" and say whether an iOS target exists.',
    );
    t.succeeded();
    t.calledTool("boss_lady_ios_facts");
  },
});
