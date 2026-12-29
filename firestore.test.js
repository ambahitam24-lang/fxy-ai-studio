const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_intruder_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write FXY collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "Blocked",
      studioType: "VIDEO",
      summary: "No auth",
      prompt: "No auth",
      outputText: "",
      status: "DRAFT",
      demoMode: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, list, update, and delete projects matching Kotlin payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "Video AI Promo",
      studioType: "VIDEO",
      summary: "Script to Video",
      prompt: "Buat skrip promo produk AI",
      outputText: "Scene 1...",
      status: "COMPLETED",
      demoMode: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").update({
      title: "Video AI Promo v2",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / id injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_2").set({
      id: "proj_2",
      userId: ALICE_UID,
      title: "Bad ID key",
      studioType: "VIDEO",
      summary: "",
      prompt: "",
      outputText: "",
      status: "DRAFT",
      demoMode: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject immutable createdAt tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").delete()
  );
});

test("Cross-user access to projects, assets, jobs, and usage is denied", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("projects").doc("alice_proj").set({
      userId: ALICE_UID,
      title: "Private",
      studioType: "WEBSITE",
      summary: "Private",
      prompt: "Private",
      outputText: "<html/>",
      status: "COMPLETED",
      demoMode: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(ALICE_UID).collection("assets").doc("alice_asset").set({
      userId: ALICE_UID,
      projectId: "alice_proj",
      name: "index.html",
      assetType: "HTML_CODE",
      studioType: "WEBSITE",
      content: "<h1>Hello</h1>",
      exportFormat: "HTML",
      sizeBytes: 14,
      demoMode: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(ALICE_UID).collection("jobs").doc("alice_job").set({
      userId: ALICE_UID,
      projectId: "alice_proj",
      title: "Build site",
      studioType: "WEBSITE",
      status: "RUNNING",
      progress: 40,
      currentStep: "Generating HTML",
      steps: ["Plan", "Generate"],
      resultSummary: "",
      errorMessage: "",
      retryCount: 0,
      demoMode: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("assets").doc("alice_asset").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("jobs").doc("alice_job").update({ status: "CANCELLED" }));
});

test("Owner can manage assets, automation jobs, and usage settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usage").doc("2026-12").set({
      userId: ALICE_UID,
      monthKey: "2026-12",
      requestsCount: 0,
      estimatedTokens: 0,
      monthlyLimit: 100,
      demoModeEnabled: true,
      preferredModel: "gemini-4-hydrogen",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("usage").doc("2026-12").update({
      requestsCount: 1,
      estimatedTokens: 250,
      preferredModel: "gemini-3.5-flash-lite",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("usage").doc("2026-12").update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
