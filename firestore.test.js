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

function validFormPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Pesquisa de Satisfação",
    description: "Avalie sua experiência com nosso atendimento.",
    category: "PESQUISA",
    accentColorKey: "CORAL",
    status: "ACTIVE",
    questions: [
      {
        questionId: "q1",
        title: "Como foi o atendimento?",
        helperText: "Selecione de 1 a 5 estrelas",
        type: "RATING",
        required: true,
        options: [],
      },
    ],
    responseCount: 0,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validResponsePayload(uid, formId, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    userId: uid,
    formId,
    respondentName: "Maria Silva",
    answers: [
      {
        questionId: "q1",
        value: "5",
        selectedOptions: [],
      },
    ],
    completionSeconds: 42,
    submittedAt: past,
    ...overrides,
  };
}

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

test("Unauthenticated user cannot list, read, or write forms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("forms").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("forms")
      .doc("form_1")
      .set(validFormPayload(ALICE_UID))
  );
});

test("Owner can list empty forms collection and create, update, and delete form", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const formsRef = aliceDb.collection("users").doc(ALICE_UID).collection("forms");

  // Empty collection list must succeed
  await assertSucceeds(formsRef.get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(formsRef.doc("form_1").set(validFormPayload(ALICE_UID)));

  // Valid partial update of editable form fields
  await assertSucceeds(
    formsRef.doc("form_1").update({
      title: "Pesquisa Atualizada",
      status: "PAUSED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid responseCount update
  await assertSucceeds(
    formsRef.doc("form_1").update({
      responseCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId field on create
  await assertFails(
    formsRef.doc("form_2").set(validFormPayload(ALICE_UID, { id: "form_2" }))
  );

  // Reject immutable createdAt mutation
  await assertFails(
    formsRef.doc("form_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    formsRef
      .doc("form_3")
      .set(validFormPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Reject invalid category
  await assertFails(
    formsRef
      .doc("form_4")
      .set(validFormPayload(ALICE_UID, { category: "INVALID" }))
  );

  // Owner can delete form
  await assertSucceeds(formsRef.doc("form_1").delete());
});

test("Cross-user access to forms and responses is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("forms")
      .doc("bob_form")
      .set(validFormPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobForms = aliceDb.collection("users").doc(BOB_UID).collection("forms");

  await assertFails(bobForms.get());
  await assertFails(bobForms.doc("bob_form").get());
  await assertFails(
    bobForms.doc("bob_form").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobForms.doc("bob_form").delete());
});

test("Owner can create, list, and delete responses only for an existing parent form", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const formsRef = aliceDb.collection("users").doc(ALICE_UID).collection("forms");

  // Orphaned response without parent form must fail
  await assertFails(
    formsRef
      .doc("missing_form")
      .collection("responses")
      .doc("resp_1")
      .set(validResponsePayload(ALICE_UID, "missing_form"))
  );

  // Create parent form
  await assertSucceeds(formsRef.doc("form_1").set(validFormPayload(ALICE_UID)));

  const responsesRef = formsRef.doc("form_1").collection("responses");
  await assertSucceeds(responsesRef.get());
  await assertSucceeds(
    responsesRef.doc("resp_1").set(validResponsePayload(ALICE_UID, "form_1"))
  );

  // Response updates are immutable (forbidden)
  await assertFails(
    responsesRef.doc("resp_1").update({
      respondentName: "Edited",
    })
  );

  // Owner can delete response
  await assertSucceeds(responsesRef.doc("resp_1").delete());
});
