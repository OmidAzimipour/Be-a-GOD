const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_athlete";
const BOB_UID = "bob_coach";
const EVE_UID = "eve_stranger";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user cannot read or write profiles or coach links", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("coachLinks").where("coachUid", "==", BOB_UID).get());
});

test("Owner can create, update, and isolate UserProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "علی رضایی",
      gender: "male",
      age: 26,
      height: 183,
      currentWeight: 88.5,
      targetWeight: 82.0,
      sportId: "bodybuilding",
      sportName: "بدنسازی و پرورش اندام",
      sportMultiplier: 1.55,
      hybridSport: false,
      workoutDays: ["Saturday", "Monday", "Wednesday"],
      strategy: "recomp_cut",
      darkTheme: true,
      coachMode: false,
      onboardingCompleted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentWeight: 87.8,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read and ghost fields
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentWeight: 87.0,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can manage days, weights, grocery, and messages subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Daily log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("days").doc("2026-12-22").set({
      userId: ALICE_UID,
      date: "2026-12-22",
      water: 6,
      eaten: ["m1", "m2"],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("days").doc("2026-12-22").update({
      water: 7,
      eaten: ["m1", "m2", "m3"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("days").get());
  await assertFails(eveDb.collection("users").doc(ALICE_UID).collection("days").get());

  // Weights
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("weights").doc("w_1").set({
      userId: ALICE_UID,
      date: "2026-12-22",
      weight: 88.0,
      note: "ناشتا",
      createdAt: ts,
    })
  );

  // Grocery
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("grocery").doc("chicken").set({
      userId: ALICE_UID,
      itemKey: "chicken",
      checked: true,
      updatedAt: ts,
    })
  );

  // Messages
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      text: "موز ندارم چی بخورم؟",
      source: "user",
      createdAt: ts,
    })
  );
  await assertFails(eveDb.collection("users").doc(ALICE_UID).collection("messages").get());
});

test("CoachLink enforces athlete consent, coach message-only updates, and query filters", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const linkId = `${BOB_UID}_${ALICE_UID}`;

  // Athlete creates link to coach
  await assertSucceeds(
    aliceDb.collection("coachLinks").doc(linkId).set({
      coachUid: BOB_UID,
      athleteUid: ALICE_UID,
      athleteName: "علی",
      sportName: "بدنسازی",
      currentWeight: 88.0,
      targetWeight: 82.0,
      targetCalories: 2300,
      targetProtein: 185,
      targetWaterCups: 14,
      todayEatenCount: 3,
      todayWater: 8,
      healthScore: 84,
      nutritionScore: 22,
      hydrationScore: 14,
      recoveryScore: 23,
      consistencyScore: 25,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Coach queries their linked athletes
  await assertSucceeds(bobDb.collection("coachLinks").where("coachUid", "==", BOB_UID).get());
  // Unfiltered list fails
  await assertFails(bobDb.collection("coachLinks").get());
  // Stranger cannot read link
  await assertFails(eveDb.collection("coachLinks").doc(linkId).get());

  // Coach can send message only
  await assertSucceeds(
    bobDb.collection("coachLinks").doc(linkId).update({
      lastCoachMessage: "آفرین قهرمان، آب بیشتری بنوش!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Coach cannot tamper with athlete weight
  await assertFails(
    bobDb.collection("coachLinks").doc(linkId).update({
      currentWeight: 70.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Athlete updates telemetry stats
  await assertSucceeds(
    aliceDb.collection("coachLinks").doc(linkId).update({
      todayWater: 10,
      healthScore: 90,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Self-improving collections and calibration offsets enforce zero-trust rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Create profile then apply bounded calibration offsets
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "علی",
      onboardingCompleted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      calorieOffset: -120,
      proteinOffset: 10,
      carbsOffset: -30,
      fatsOffset: -5,
      mealSimplificationNote: "تجمیع میان‌وعده عصرانه با شام",
      lastCalibrationDate: "2026-12-22",
      lastCalibrationSummary: "کاهش ۱۲۰ کالری به دلیل توقف وزن",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      calorieOffset: -2000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Dynamic Knowledge Base: customSports
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customSports").doc("padel_pro").set({
      userId: ALICE_UID,
      sportKey: "padel_pro",
      sportName: "پدل حرفه‌ای",
      category: "ورزش راکتی",
      multiplier: 1.62,
      preFuel: "موز و آب الکترولیت",
      postFuel: "مرغ و برنج",
      alert: "۳۰ دقیقه تا پدل",
      hybridSport: false,
      hybridSummary: "",
      keywords: ["پدل", "padel"],
      createdAt: ts,
    })
  );
  await assertFails(eveDb.collection("users").doc(ALICE_UID).collection("customSports").get());

  // Dynamic Knowledge Base: customSwaps
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customSwaps").doc("quinoa_swap").set({
      userId: ALICE_UID,
      swapKey: "quinoa_swap",
      name: "۱ پیمانه کینوا پخته",
      macros: "۳۹g کربوهیدرات + ۸g پروتئین",
      keywords: ["کینوا", "quinoa"],
      swapNames: ["برنج قهوه‌ای", "جو دوسر"],
      swapNotes: ["کربوهیدرات مشابه", "فیبر بالا"],
      createdAt: ts,
    })
  );

  // Feedback Memory: create and flip sentiment
  const fbRef = aliceDb.collection("users").doc(ALICE_UID).collection("feedback").doc("swap_abc123");
  await assertSucceeds(
    fbRef.set({
      userId: ALICE_UID,
      targetType: "swap",
      targetKey: "swap_abc123",
      label: "ماهی قزل‌آلا",
      sentiment: "dislike",
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    fbRef.update({
      sentiment: "like",
      label: "ماهی قزل‌آلا",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    fbRef.update({
      targetKey: "tampered_key",
      sentiment: "like",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(eveDb.collection("users").doc(ALICE_UID).collection("feedback").get());
});

test("appConfig/global allows signed-in read-only get and blocks client writes and unauthenticated reads", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("appConfig").doc("global").set({
      bannerEnabled: true,
      bannerTitle: "به‌روزرسانی زنده",
      bannerMessage: "خوش آمدید به GODgym",
      latestVersionCode: 1,
      latestVersionName: "1.0",
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(aliceDb.collection("appConfig").doc("global").get());
  await assertFails(aliceDb.collection("appConfig").doc("other").get());
  await assertFails(aliceDb.collection("appConfig").get());
  await assertFails(
    aliceDb.collection("appConfig").doc("global").set({ bannerTitle: "hacked" })
  );
  await assertFails(anonDb.collection("appConfig").doc("global").get());
});


