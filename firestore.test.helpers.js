const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const firebaseCompat = require(require.resolve("firebase/compat/app", {
  paths: [require.resolve("@firebase/rules-unit-testing")],
}));
require(require.resolve("firebase/compat/firestore", {
  paths: [require.resolve("@firebase/rules-unit-testing")],
}));

const FieldValue = firebaseCompat.firestore.FieldValue;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function registerFirestoreTestEnv() {
  let testEnv;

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

  return () => testEnv;
}

module.exports = {
  registerFirestoreTestEnv,
  assertFails,
  assertSucceeds,
  FieldValue,
  ALICE_UID,
  BOB_UID,
};
