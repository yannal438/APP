const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_parent_1";
const BOB_UID = "bob_student_2";
const CHARLIE_UID = "charlie_outsider_3";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedFamilyWithAlice(familyId = "fam_1", inviteCode = "SCO123") {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("families").doc(familyId).set({
      name: "Famille Martin",
      studentName: "Léo",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      inviteCode,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("family_invites").doc(inviteCode).set({
      familyId,
      familyName: "Famille Martin",
      ownerId: ALICE_UID,
      createdAt: past,
    });
  });
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("families").get());
  await assertFails(unauthDb.collection("homeworks").get());
  await assertFails(unauthDb.collection("grades").get());
  await assertFails(unauthDb.collection("weekly_goals").get());
  await assertFails(unauthDb.collection("timetable_slots").get());
  await assertFails(unauthDb.collection("family_invites").doc("SCO123").get());
});

test("UserProfile: owner can create, update role/reminders, and outsider is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Maman",
      activeRole: "PARENT",
      remindersEnabled: true,
      reminderHour: 17,
      reminderMinute: 30,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update allowed (including deadline alert preferences)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeRole: "STUDENT",
      activeFamilyId: "fam_1",
      deadlineAlertsEnabled: true,
      advanceReminderHours: 12,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-range advanceReminderHours
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      advanceReminderHours: 200,
      updatedAt: new Date(Date.now() - 750),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Léo",
      activeRole: "STUDENT",
      remindersEnabled: true,
      reminderHour: 18,
      reminderMinute: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: past }));
});

test("Family & FamilyInvite: create, lookup by code, join, and deny listing invites", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("families").doc("fam_1").set({
      name: "Famille Martin",
      studentName: "Léo",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      inviteCode: "SCO123",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("family_invites").doc("SCO123").set({
      familyId: "fam_1",
      familyName: "Famille Martin",
      ownerId: ALICE_UID,
      createdAt: past,
    })
  );

  // Invites cannot be listed
  await assertFails(bobDb.collection("family_invites").get());
  // Bob can look up exact invite code
  await assertSucceeds(bobDb.collection("family_invites").doc("SCO123").get());

  // Bob joins family
  await assertSucceeds(
    bobDb.collection("families").doc("fam_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Filtered family query succeeds for member
  await assertSucceeds(
    bobDb.collection("families").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Unfiltered family query fails
  await assertFails(charlieDb.collection("families").get());
  // Outsider cannot read fam_1
  await assertFails(charlieDb.collection("families").doc("fam_1").get());
});

test("Homeworks: Kotlin-aligned create, partial update, query alignment, and outsider denial", async () => {
  await seedFamilyWithAlice("fam_1", "SCO123");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("homeworks").doc("hw_1").set({
      familyId: "fam_1",
      memberUids: [ALICE_UID],
      createdBy: ALICE_UID,
      subject: "Mathématiques",
      title: "Exercices page 42",
      notes: "Faire les numéros 1 à 4",
      dueDateMillis: Date.now() + 86400000,
      priority: "HIGH",
      completed: false,
      parentValidated: false,
      estimatedMinutes: 30,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update: mark completed
  await assertSucceeds(
    aliceDb.collection("homeworks").doc("hw_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: edit homework details (matches ScoFamilleRepository.updateHomework)
  await assertSucceeds(
    aliceDb.collection("homeworks").doc("hw_1").update({
      subject: "Physique-Chimie",
      title: "Exercices page 44",
      notes: "Revoir la leçon avant",
      dueDateMillis: Date.now() + 172800000,
      priority: "NORMAL",
      estimatedMinutes: 45,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' inside document body
  await assertFails(
    aliceDb.collection("homeworks").doc("hw_2").set({
      id: "hw_2",
      familyId: "fam_1",
      memberUids: [ALICE_UID],
      createdBy: ALICE_UID,
      subject: "Français",
      title: "Dictée",
      dueDateMillis: Date.now() + 86400000,
      priority: "NORMAL",
      completed: false,
      parentValidated: false,
      estimatedMinutes: 20,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Query aligned with rules
  await assertSucceeds(
    aliceDb
      .collection("homeworks")
      .where("familyId", "==", "fam_1")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );

  // Unfiltered query denied
  await assertFails(aliceDb.collection("homeworks").get());
  // Outsider denied
  await assertFails(charlieDb.collection("homeworks").doc("hw_1").get());
});

test("Grades & WeeklyGoals: create, update, bounds validation, and query alignment", async () => {
  await seedFamilyWithAlice("fam_1", "SCO123");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Valid grade (float score) with studentName
  await assertSucceeds(
    aliceDb.collection("grades").doc("grade_1").set({
      familyId: "fam_1",
      memberUids: [ALICE_UID],
      createdBy: ALICE_UID,
      studentName: "Léo",
      subject: "Physique-Chimie",
      assessmentTitle: "Contrôle Optique",
      score: 16.5,
      maxScore: 20,
      coefficient: 2.0,
      dateMillis: Date.now() - 3600000,
      teacherComment: "Très bien rédigé",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Adding a second child to family.childrenNames and customSubjects succeeds
  await assertSucceeds(
    aliceDb.collection("families").doc("fam_1").update({
      childrenNames: ["Léo", "Emma"],
      customSubjects: ["Physique-Chimie", "Espagnol"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Oversized studentName on grade rejected
  await assertFails(
    aliceDb.collection("grades").doc("grade_bad_child").set({
      familyId: "fam_1",
      memberUids: [ALICE_UID],
      createdBy: ALICE_UID,
      studentName: "A".repeat(41),
      subject: "Maths",
      assessmentTitle: "Test",
      score: 14,
      maxScore: 20,
      coefficient: 1.0,
      dateMillis: Date.now(),
      createdAt: past,
      updatedAt: past,
    })
  );

  // Score > maxScore rejected
  await assertFails(
    aliceDb.collection("grades").doc("grade_bad").set({
      familyId: "fam_1",
      memberUids: [ALICE_UID],
      createdBy: ALICE_UID,
      subject: "Maths",
      assessmentTitle: "Test",
      score: 25,
      maxScore: 20,
      coefficient: 1.0,
      dateMillis: Date.now(),
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid weekly goal
  await assertSucceeds(
    aliceDb.collection("weekly_goals").doc("goal_1").set({
      familyId: "fam_1",
      memberUids: [ALICE_UID],
      createdBy: ALICE_UID,
      title: "Lire 20 minutes par soir",
      subject: "Français",
      targetCount: 5,
      currentCount: 2,
      rewardNote: "Choix du film vendredi",
      weekLabel: "Semaine 51",
      completed: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update incrementing goal
  await assertSucceeds(
    aliceDb.collection("weekly_goals").doc("goal_1").update({
      currentCount: 5,
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Query aligned
  await assertSucceeds(
    aliceDb
      .collection("grades")
      .where("familyId", "==", "fam_1")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertSucceeds(
    aliceDb
      .collection("weekly_goals")
      .where("familyId", "==", "fam_1")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );

  // Outsider denied
  await assertFails(charlieDb.collection("grades").doc("grade_1").get());
  await assertFails(charlieDb.collection("weekly_goals").doc("goal_1").get());
});

test("TimetableSlots: create, edit, time/day bounds validation, query alignment, and outsider denial", async () => {
  await seedFamilyWithAlice("fam_1", "SCO123");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("timetable_slots").doc("slot_1").set({
      familyId: "fam_1",
      memberUids: [ALICE_UID],
      createdBy: ALICE_UID,
      studentName: "Léo",
      dayOfWeek: 1,
      startMinutes: 510,
      endMinutes: 570,
      subject: "Mathématiques",
      room: "Salle B12",
      teacher: "M. Bernard",
      note: "Apporter la calculatrice",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update
  await assertSucceeds(
    aliceDb.collection("timetable_slots").doc("slot_1").update({
      dayOfWeek: 2,
      startMinutes: 540,
      endMinutes: 600,
      subject: "Physique-Chimie",
      room: "Labo 2",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid time range (endMinutes <= startMinutes) rejected
  await assertFails(
    aliceDb.collection("timetable_slots").doc("slot_bad_time").set({
      familyId: "fam_1",
      memberUids: [ALICE_UID],
      createdBy: ALICE_UID,
      dayOfWeek: 3,
      startMinutes: 600,
      endMinutes: 600,
      subject: "Français",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Out-of-range dayOfWeek (7) rejected
  await assertFails(
    aliceDb.collection("timetable_slots").doc("slot_bad_day").set({
      familyId: "fam_1",
      memberUids: [ALICE_UID],
      createdBy: ALICE_UID,
      dayOfWeek: 7,
      startMinutes: 540,
      endMinutes: 600,
      subject: "Anglais",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Query aligned with repository
  await assertSucceeds(
    aliceDb
      .collection("timetable_slots")
      .where("familyId", "==", "fam_1")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );

  // Unfiltered query & outsider denied
  await assertFails(aliceDb.collection("timetable_slots").get());
  await assertFails(charlieDb.collection("timetable_slots").doc("slot_1").get());
});
