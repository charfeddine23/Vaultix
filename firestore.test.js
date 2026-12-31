const { test } = require("node:test");
const {
  registerFirestoreTestEnv,
  assertFails,
  assertSucceeds,
  FieldValue,
  ALICE_UID,
  BOB_UID,
} = require("./firestore.test.helpers");

const getTestEnv = registerFirestoreTestEnv();

test("Unauthenticated user: denied read/write across all user paths", async () => {
  const testEnv = getTestEnv();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      lastSyncedAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner: user profile create, partial update, and shadow/cross-user rejection", async () => {
  const testEnv = getTestEnv();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      firstName: "Alice",
      lastName: "Benali",
      displayName: "Alice Benali",
      email: "alice@example.com",
      language: "en",
      themeMode: "DARK",
      designStyle: "LIQUID_GLASS",
      lastSyncedAt: created,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      localUsername: "AliceDZ",
      lastSyncedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      password: "raw-password",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Transactions subcollection: owner create/update/list succeed; extra id or future timestamp fail", async () => {
  const testEnv = getTestEnv();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "INCOME",
      amount: 85000,
      category: "salary",
      title: "Monthly Salary",
      note: "April",
      dateMillis: Date.now() - 10000,
      salaryCredit: true,
      paidFromSavings: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amount: 90000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").set({
      id: "tx_2",
      userId: ALICE_UID,
      type: "EXPENSE",
      amount: 500,
      category: "food",
      title: "Coffee",
      note: "",
      dateMillis: Date.now() - 10000,
      salaryCredit: false,
      paidFromSavings: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_3").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amount: 500,
      category: "food",
      title: "Future",
      note: "",
      dateMillis: Date.now(),
      salaryCredit: false,
      paidFromSavings: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
});

test("Debts & vault_settings & encrypted_backups: strict schema and secret exclusion", async () => {
  const testEnv = getTestEnv();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").set({
      userId: ALICE_UID,
      type: "OWED_BY_ME",
      personName: "Karim",
      amount: 12000,
      note: "Loan",
      dueDateMillis: Date.now() + 86400000,
      autoPayOnDueDate: true,
      paid: false,
      createdDateMillis: Date.now() - 10000,
      recurringMonthlyInstallment: true,
      monthlyInstallmentAmount: 6000,
      installmentDayOfMonth: 18,
      remainingAmount: 12000,
      lastInstallmentCreditedMonth: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      type: "OWED_BY_ME",
      personName: "Karim",
      amount: 12000,
      note: "Loan",
      dueDateMillis: Date.now() + 86400000,
      autoPayOnDueDate: true,
      paid: false,
      paidDateMillis: FieldValue.delete(),
      createdDateMillis: Date.now() - 10000,
      recurringMonthlyInstallment: true,
      monthlyInstallmentAmount: 6000,
      installmentDayOfMonth: 18,
      remainingAmount: 6000,
      lastInstallmentCreditedMonth: "2026-12",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      paid: true,
      paidDateMillis: Date.now() - 1200,
      remainingAmount: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_1").update({
      paid: false,
      paidDateMillis: FieldValue.delete(),
      remainingAmount: 6000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const fullPrimaryPayload = {
    userId: ALICE_UID,
    firstName: "أليس",
    lastName: "بن علي",
    localUsername: "alicedz",
    localWilayaCode: "16",
    localWilayaName: "الجزائر",
    localCommuneName: "الجزائر الوسطى",
    salaryAmount: 85000,
    salaryPayday: 25,
    salaryEmployer: "Enterprise",
    salaryAutoCredit: true,
    lastCreditedMonthYear: "2026-11",
    biometricEnabled: true,
    autoLockTimeoutSeconds: 60,
    hasCompletedPermissionsOnboarding: true,
    savingsWalletBalance: 10000,
    savingsExternalBalance: 5000,
    savingsGoalAmount: 50000,
    savingsHistoryJson: "[]",
    includeAssetsInSavingsTotal: true,
    goldAssetHoldingsJson: "[{\"id\":\"g1\",\"karat\":18,\"grams\":12.5}]",
    binanceHoldingsJson: "[{\"id\":\"b1\",\"symbol\":\"USDT\",\"quantity\":100}]",
    cardHubOrderJson: "[\"CLASSIC\",\"VISA\",\"THIRD\"]",
    classicCardBankStyle: "EDAHABIA",
    classicCardHolderName: "ALICE",
    classicCardExpiry: "11/29",
    visaCardProvider: "DEFAULT",
    visaCardHolderName: "ALICE",
    visaCardExpiry: "08/28",
    visaCardBalance: 250.5,
    thirdCardEnabled: false,
    thirdCardProvider: "BINANCE",
    thirdCardHolderName: "ALICE",
    thirdCardExpiry: "08/28",
    thirdCardBalance: 100.0,
    language: "ar",
    themeMode: "DARK",
    designStyle: "LIQUID_GLASS",
    stealthMode: false,
    breathingGlowEnabled: true,
    screenshotProtectionEnabled: false,
    amoledBlackEnabled: true,
    glassIntensity: "TRANSLUCENT",
    cornerStyle: "PILL",
    fontStylePreference: "MODERN",
    tabularNumbersEnabled: true,
    layoutDensity: "COMFORTABLE",
    reduceMotionEnabled: false,
    powerSavingModeEnabled: false,
    hapticFeedbackEnabled: true,
    stealthOnLaunch: false,
    liquidGlassLabEnabled: true,
    liquidGlassCornerRadiusDp: 28,
    liquidGlassBlurRadiusDp: 24,
    liquidGlassRefractionStrength: 18,
    liquidGlassEdgeFalloff: 0.32,
    liquidGlassLensZoom: 1.06,
    liquidGlassRefractionCurve: 2.5,
    liquidGlassChromaticDispersion: 0.12,
    liquidGlassSpecularStrength: 1.0,
    liquidGlassTintAlpha: 0.44,
    liquidGlassAccentGlowAlpha: 0.28,
    lastBackupTimestamp: 1700000123000,
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").set(fullPrimaryPayload)
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      ...fullPrimaryPayload,
      salaryAmount: 92000,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      glassIntensity: "SOLID",
      amoledBlackEnabled: false,
      powerSavingModeEnabled: true,
      liquidGlassLabEnabled: false,
      liquidGlassCornerRadiusDp: 20,
      liquidGlassEdgeFalloff: 0.6000000238418579,
      liquidGlassLensZoom: 0.8999999761581421,
      liquidGlassChromaticDispersion: 0.30000001192092896,
      liquidGlassTintAlpha: 0.11999999731779099,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      powerSavingModeEnabled: "yes",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      glassIntensity: "INVALID_INTENSITY",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      liquidGlassLensZoom: 5.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      liquidGlassCornerRadiusDp: "bad",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      visaCardBalance: -5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      savingsExternalBalance: -100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").set({
      ...fullPrimaryPayload,
      userId: null,
      createdAt: null,
    });
  });
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      ...fullPrimaryPayload,
      userId: ALICE_UID,
      createdAt: new Date(Date.now() - 800),
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      createdAt: new Date(Date.now() - 400),
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("assets").set({
      userId: ALICE_UID,
      goldAssetHoldingsJson: "[{\"id\":\"g1\",\"karat\":18,\"grams\":12.5}]",
      binanceHoldingsJson: "[{\"id\":\"b1\",\"symbol\":\"USDT\",\"quantity\":100}]",
      binancePricesJson: "[]",
      binanceLastPriceSyncMillis: 1700000000000,
      squareMarketSnapshotJson: "",
      squareLastPriceSyncMillis: 1700000000000,
      squareDailyBaselineJson: "",
      squarePinnedIdsJson: "[\"EUR\",\"USD\"]",
      squareSyncIntervalMinutes: 60,
      squareEnabledSourceIdsJson: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("sms_sync").set({
      userId: ALICE_UID,
      baridiMobSmsSyncEnabled: true,
      pendingSmsSuggestionsJson: "[]",
      processedSmsKeysJson: "[]",
      smsSyncBaselineTimestampMillis: 0,
      latestSmsBalanceAmount: -1,
      latestSmsBalanceUpdatedAt: 0,
      smsBalanceHistoryJson: "[]",
      detectedSmsTaxesJson: "[]",
      detectedFailedSmsTransactionsJson: "[]",
      dismissedFailedSmsIdsJson: "[]",
      autoAddTaxesEnabled: false,
      autoAddTaxesBaselineMillis: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("assets").set({
      userId: "",
      goldAssetHoldingsJson: "[]",
      binanceHoldingsJson: "[]",
      binancePricesJson: "[]",
      binanceLastPriceSyncMillis: 0,
      squareMarketSnapshotJson: "",
      squareLastPriceSyncMillis: 0,
      squareDailyBaselineJson: "",
      squarePinnedIdsJson: "[]",
      squareSyncIntervalMinutes: 60,
      squareEnabledSourceIdsJson: "",
      createdAt: null,
      updatedAt: created,
    });
  });
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("assets").update({
      userId: ALICE_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("primary").update({
      vaultKeysJson: "[{\"secret\":\"1234\"}]",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vault_settings").doc("sms_sync").update({
      latestSmsBalanceRawSnippet: "Secret SMS body",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("encrypted_backups").doc("latest").set({
      userId: ALICE_UID,
      format: "VAULTIX_ENC_V1",
      envelopeJson: "{\"vaultixBackupFormat\":\"VAULTIX_ENC_V1\"}",
      appVersion: "1.0.3",
      createdAt: created,
      updatedAt: created,
    })
  );
});
