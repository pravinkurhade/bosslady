import { slackChannel } from "@grok/agent-sdk/channels/slack";

export default slackChannel({
  envPrefix: "ANDROID_EXPERT",
  suggestedPrompts: [
    {
      title: "Bill flow bug",
      message:
        "Walk me through diagnosing a Boss Lady new-bill or PDF issue on Android.",
    },
    {
      title: "Barcode scan",
      message:
        "How does Boss Lady barcode scanning work, and what should I check if scan fails?",
    },
    {
      title: "Room change",
      message:
        "I need to change a Room entity in Boss Lady — what files and migration steps matter?",
    },
  ],
});
