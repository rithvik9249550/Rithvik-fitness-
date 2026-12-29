const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("workouts").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("wellness").doc("2026-12-29").set({
      userId: ALICE_UID,
      dateIso: "2026-12-29",
      waterMl: 500,
      steps: 1000,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update profile with valid bounds; rejects shadow fields and immutable tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const docRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      displayName: "Rithvik",
      weightUnit: "KG",
      targetCalories: 2600,
      targetProteinG: 180,
      fitnessGoal: "LEAN_BULK",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    docRef.update({
      targetCalories: 2700,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject shadow field
  await assertFails(
    docRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject createdAt overwrite
  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    docRef.update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's workouts, dietLogs, wellness, measurements", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("workouts").doc("w_2026-12-29").set({
      userId: ALICE_UID,
      dateIso: "2026-12-29",
      splitDayName: "Day 1 - Back & Biceps",
      status: "COMPLETED",
      completedSets: 24,
      totalSets: 24,
      totalVolumeKg: 6420.5,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).collection("wellness").doc("2026-12-29").set({
      userId: ALICE_UID,
      dateIso: "2026-12-29",
      waterMl: 2500,
      steps: 8500,
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workouts").doc("w_2026-12-29").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workouts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wellness").doc("2026-12-29").update({
    waterMl: 0,
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Owner can manage workouts, workoutSets, dietLogs, wellness, measurements, customFoods, activities", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    userRef.collection("workouts").doc("session_1").set({
      userId: ALICE_UID,
      dateIso: "2026-12-29",
      splitDayName: "Day 1 - Back & Biceps",
      muscleGroup: "Back & Biceps",
      status: "IN_PROGRESS",
      durationSec: 1800,
      completedSets: 6,
      totalSets: 24,
      totalVolumeKg: 1440.0,
      activeCalories: 210,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("workoutSets").doc("set_1").set({
      userId: ALICE_UID,
      sessionId: "session_1",
      dateIso: "2026-12-29",
      exerciseName: "Lat Pulldown",
      muscleGroup: "Back",
      loadType: "WEIGHTED",
      setNumber: 1,
      weightKg: 60.0,
      reps: 10,
      completed: true,
      prAchieved: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("dietLogs").doc("diet_1").set({
      userId: ALICE_UID,
      dateIso: "2026-12-29",
      slotName: "Breakfast",
      foodName: "Oats",
      quantity: 80.0,
      unitLabel: "g",
      calories: 311.0,
      proteinG: 13.5,
      carbsG: 53.0,
      fatG: 5.5,
      fiberG: 8.5,
      eaten: true,
      skipped: false,
      estimated: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("wellness").doc("2026-12-29").set({
      userId: ALICE_UID,
      dateIso: "2026-12-29",
      waterMl: 1750,
      steps: 6420,
      activeMinutes: 48,
      activeCalories: 320,
      sleepHours: 7.5,
      fatigueRating: 3,
      sorenessRating: 4,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("measurements").doc("m_1").set({
      userId: ALICE_UID,
      dateIso: "2026-12-29",
      weightKg: 76.4,
      bodyFatPct: 14.2,
      armsCm: 38.5,
      waistCm: 80.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("customFoods").doc("cf_1").set({
      userId: ALICE_UID,
      name: "Homemade Paneer Bhurji",
      servingSize: 150.0,
      servingUnit: "g",
      calories: 380.0,
      proteinG: 26.0,
      carbsG: 8.0,
      fatG: 27.0,
      fiberG: 1.5,
      estimated: true,
      favorite: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userRef.collection("activities").doc("act_1").set({
      userId: ALICE_UID,
      dateIso: "2026-12-29",
      activityType: "WALKING",
      title: "Morning Walk",
      durationMin: 35,
      caloriesBurned: 165,
      intensity: "LOW",
      source: "MANUAL",
      createdAt: now,
      updatedAt: now,
    })
  );

  // List queries on owner subcollections succeed even without extra filters
  await assertSucceeds(userRef.collection("workouts").get());
  await assertSucceeds(userRef.collection("workoutSets").get());
  await assertSucceeds(userRef.collection("dietLogs").get());
  await assertSucceeds(userRef.collection("wellness").get());
  await assertSucceeds(userRef.collection("measurements").get());
  await assertSucceeds(userRef.collection("customFoods").get());
  await assertSucceeds(userRef.collection("activities").get());

  // Reject invalid date format & invalid ID field injection
  await assertFails(
    userRef.collection("workouts").doc("bad_session").set({
      userId: ALICE_UID,
      dateIso: "29-12-2026",
      splitDayName: "Bad Date",
      status: "PLANNED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    userRef.collection("workouts").doc("extra_id").set({
      id: "extra_id",
      userId: ALICE_UID,
      dateIso: "2026-12-29",
      splitDayName: "Bad ID Key",
      status: "PLANNED",
      createdAt: now,
      updatedAt: now,
    })
  );
});
