import { defineTool } from "@grok/agent-sdk/tools";
import * as z from "zod/v4";

type Topic = "overview" | "android_parity" | "recommended_stack" | "port_order";

const FACTS: Record<Topic, { topic: Topic; facts: string[] }> = {
  overview: {
    topic: "overview",
    facts: [
      "Boss Lady is a staff shop app for fashion and imitation jewellery.",
      "Repository pravinkurhade/bosslady currently ships Android only (Kotlin/Compose).",
      "No Xcode / Swift package exists in the repo yet.",
      "iOS work should mirror staff flows, not invent a separate product.",
    ],
  },
  android_parity: {
    topic: "android_parity",
    facts: [
      "Parity screens: home, products CRUD, bills/POS, barcode scan, analytics, shop details, settings.",
      "Domain to preserve: Money, InvoiceCalculator, Excel product import, sales reporting.",
      "Android persistence: Room + DataStore; iOS should pick SwiftData or SQLite with clear migration story.",
      "Android package id today: com.example.bosslady.",
    ],
  },
  recommended_stack: {
    topic: "recommended_stack",
    facts: [
      "SwiftUI + Observation / @Observable stores for UI state.",
      "NavigationStack for staff tabs similar to Compose NavHost routes.",
      "Barcode: AVFoundation or a maintained scanner SDK; keep scan → product lookup explicit.",
      "PDF bills: PDFKit; share sheet for staff handoff.",
    ],
  },
  port_order: {
    topic: "port_order",
    facts: [
      "1) Domain types (money, invoice) with unit tests.",
      "2) Product catalog + shop profile persistence.",
      "3) New bill / POS flow.",
      "4) Barcode scan into line items.",
      "5) Analytics and PDF export.",
      "Defer KMP until a second platform is actively shipping.",
    ],
  },
};

export default defineTool({
  description:
    "Return grounded Boss Lady iOS porting facts (Android-only repo today).",
  execution: "server",
  effect: "read",
  inputSchema: z.object({
    topic: z
      .enum(["overview", "android_parity", "recommended_stack", "port_order"])
      .describe("Which fact set to return."),
  }),
  async execute({ topic }) {
    return FACTS[topic];
  },
});
