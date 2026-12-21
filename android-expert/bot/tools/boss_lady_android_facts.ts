import { defineTool } from "@grok/agent-sdk/tools";
import * as z from "zod/v4";

type Topic = "overview" | "modules" | "stack" | "tests";

const FACTS: Record<Topic, { topic: Topic; facts: string[] }> = {
  overview: {
    topic: "overview",
    facts: [
      "Boss Lady is a staff Android app for fashion and imitation jewellery shops.",
      "Package / applicationId: com.example.bosslady.",
      "Entry: MainActivity → BossLadyApp Compose navigation.",
      "Core jobs: products, billing/POS, barcode scan, analytics, shop profile, settings.",
    ],
  },
  modules: {
    topic: "modules",
    facts: [
      "ui/: Compose screens (home, products, bills, scan, analytics, shop, settings, theme).",
      "data/: ShopRepository, AppSettingsStore, ShopProfileStore, ProductSeed.",
      "data/local/: Room BossLadyDatabase, entities, DAOs.",
      "domain/: Money, InvoiceCalculator, ExcelProducts, SalesReport, ShopDefaults.",
    ],
  },
  stack: {
    topic: "stack",
    facts: [
      "Kotlin + Jetpack Compose Material 3, Navigation Compose, ViewModel.",
      "Room + KSP, DataStore preferences, Coroutines.",
      "CameraX + ML Kit barcode; Play Services code scanner.",
      "compileSdk/targetSdk 37, minSdk 24, Java 11 bytecode.",
    ],
  },
  tests: {
    topic: "tests",
    facts: [
      "Unit: app/src/test/... ShopLogicTest and ExampleUnitTest.",
      "Instrumented: ShopFlowTest and ExampleInstrumentedTest under androidTest.",
      "Prefer extending ShopLogicTest for domain math; ShopFlowTest for UI flows.",
    ],
  },
};

export default defineTool({
  description:
    "Return grounded Boss Lady Android stack or module facts for this repo.",
  execution: "server",
  effect: "read",
  inputSchema: z.object({
    topic: z
      .enum(["overview", "modules", "stack", "tests"])
      .describe("Which fact set to return."),
  }),
  async execute({ topic }) {
    return FACTS[topic];
  },
});
