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
const EVE_UID = "eve_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Personal list and task isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/lists`).doc("work").set({
      userId: ALICE_UID,
      name: "کارها",
      colorKey: "BLUE",
      iconKey: "WORK",
      groupName: "شخصی",
      pinned: true,
      sortOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/lists`).doc("work").update({
      groupName: "اداری",
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/lists`).doc("work").update({
      groupName: "ا".repeat(45),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_rem").set({
      userId: ALICE_UID,
      listId: "default_tasks",
      title: "تماس با پزشک",
      note: "",
      completed: false,
      important: true,
      myDay: true,
      reminderAtEpochMs: Date.now() + 3600000,
      repeatRule: "NONE",
      steps: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_bad_rem").set({
      userId: ALICE_UID,
      listId: "default_tasks",
      title: "نامعتبر",
      note: "",
      completed: false,
      important: false,
      myDay: false,
      reminderAtEpochMs: -100,
      repeatRule: "NONE",
      steps: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/lists`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/tasks`).get());
});

test("Shared list creation, invite-code join, collaborative edit, and leave", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("shared_lists").doc("shared_1").set({
      ownerId: ALICE_UID,
      name: "خرید خانه",
      colorKey: "TEAL",
      iconKey: "SHOPPING",
      inviteCode: "K7M4P9",
      memberUids: [ALICE_UID],
      members: [{ uid: ALICE_UID, name: "Alice" }],
      tasks: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("list_invites").doc("K7M4P9").set({
      ownerId: ALICE_UID,
      listId: "shared_1",
      listName: "خرید خانه",
      createdAt: now,
    })
  );

  // Scraping invites denied
  await assertFails(bobDb.collection("list_invites").get());

  // Exact lookup allowed
  await assertSucceeds(bobDb.collection("list_invites").doc("K7M4P9").get());

  // Non-member cannot read shared list before joining
  await assertFails(bobDb.collection("shared_lists").doc("shared_1").get());

  // Unfiltered list query denied
  await assertFails(bobDb.collection("shared_lists").get());

  // Bob joins with valid invite
  await assertSucceeds(
    bobDb.collection("shared_lists").doc("shared_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      members: [
        { uid: ALICE_UID, name: "Alice" },
        { uid: BOB_UID, name: "Bob" },
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can now query shared lists where he is a member and add tasks
  await assertSucceeds(
    bobDb.collection("shared_lists").where("memberUids", "array-contains", BOB_UID).get()
  );

  await assertSucceeds(
    bobDb.collection("shared_lists").doc("shared_1").update({
      tasks: [
        {
          id: "t1",
          title: "نان و شیر",
          note: "",
          completed: false,
          important: true,
          reminderAtEpochMs: Date.now() + 7200000,
          repeatRule: "NONE",
          steps: [],
          createdByUid: BOB_UID,
          createdAtEpochMs: Date.now() - 1000,
        },
      ],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot rename list (owner only)
  await assertFails(
    bobDb.collection("shared_lists").doc("shared_1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Eve cannot access Bob/Alice's shared list
  await assertFails(eveDb.collection("shared_lists").doc("shared_1").get());
  await assertFails(eveDb.collection("shared_lists").doc("shared_1").delete());

  // Bob can leave the list
  await assertSucceeds(
    bobDb.collection("shared_lists").doc("shared_1").update({
      memberUids: [ALICE_UID],
      members: [{ uid: ALICE_UID, name: "Alice" }],
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Owner can delete shared list and invite
  await assertSucceeds(aliceDb.collection("shared_lists").doc("shared_1").delete());
  await assertSucceeds(aliceDb.collection("list_invites").doc("K7M4P9").delete());
});
