import { slackChannel } from "@grok/agent-sdk/channels/slack";

export default slackChannel({
  envPrefix: "IOS_EXPERT",
  suggestedPrompts: [
    {
      title: "Port plan",
      message:
        "Propose a Boss Lady iOS port order that matches the Android staff flows.",
    },
    {
      title: "SwiftUI bills",
      message:
        "How should we model the Boss Lady new-bill / POS flow in SwiftUI?",
    },
    {
      title: "Barcode on iOS",
      message:
        "What barcode approach fits Boss Lady on iOS, given the Android CameraX/ML Kit path?",
    },
  ],
});
