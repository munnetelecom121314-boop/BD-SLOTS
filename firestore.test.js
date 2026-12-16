const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alicebd123";
const BOB_UID = "bobbd456";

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

function buildWalletPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Royal Player",
    coins: 100,
    totalSpins: 0,
    totalWon: 0,
    biggestWin: 0,
    dailyStreak: 0,
    dailyReminderEnabled: false,
    referralCode: `BD${uid.slice(0, 6).toUpperCase()}`,
    referralClaimed: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildJackpotPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    jackpotId: "royal_grand",
    poolCoins: 5000,
    totalContributions: 0,
    totalJackpotsWon: 0,
    lastWonAmount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write wallets, spins, or jackpots", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("jackpots").doc("royal_grand").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildWalletPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("jackpots").doc("royal_grand").set(buildJackpotPayload())
  );
});

test("Owner can create wallet and jackpot seed; cross-user wallet access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildWalletPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("jackpots").doc("royal_grand").set(buildJackpotPayload())
  );

  // Forged jackpot seed or coins on create rejected
  await assertFails(
    bobDb.collection("jackpots").doc("other_pool").set(buildJackpotPayload({ jackpotId: "other_pool" }))
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ coins: 999999, updatedAt: new Date(Date.now() - 500) })
  );
});

test("Atomic spin feeds progressive jackpot pool and creates valid SpinRecord", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildWalletPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("jackpots").doc("royal_grand").set(buildJackpotPayload())
  );

  const now = new Date(Date.now() - 500);
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 95,
    totalSpins: 1,
    totalWon: 0,
    biggestWin: 0,
    updatedAt: now,
  });
  batch.update(aliceDb.collection("jackpots").doc("royal_grand"), {
    poolCoins: 5001,
    totalContributions: 1,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID).collection("spins").doc("spin_1"), {
    userId: ALICE_UID,
    type: "SPIN",
    betAmount: 5,
    winAmount: 0,
    jackpotContribution: 1,
    jackpotPayout: 0,
    reels: ["COIN", "MANGO", "LOTUS"],
    label: "+৳1 TK fed to Grand Jackpot Pool",
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Standalone jackpot feed without incrementing user totalSpins fails
  await assertFails(
    aliceDb.collection("jackpots").doc("royal_grand").update({
      poolCoins: 5010,
      totalContributions: 10,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Atomic Grand Jackpot payout resets pool to 5000 and credits winner", async () => {
  const past = new Date(Date.now() - 60000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(buildWalletPayload(ALICE_UID, { createdAt: past, updatedAt: past }));
    await db.collection("jackpots").doc("royal_grand").set(
      buildJackpotPayload({ poolCoins: 5420, totalContributions: 420, createdAt: past, updatedAt: past })
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 500);
  const winTotal = 5420 + 250; // pool + 50x5 bet

  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 100 - 5 + winTotal,
    totalSpins: 1,
    totalWon: winTotal,
    biggestWin: winTotal,
    updatedAt: now,
  });
  batch.update(aliceDb.collection("jackpots").doc("royal_grand"), {
    poolCoins: 5000,
    totalJackpotsWon: 1,
    lastWinnerUid: ALICE_UID,
    lastWinnerName: "Royal Player",
    lastWonAmount: 5420,
    lastWonAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID).collection("spins").doc("spin_grand"), {
    userId: ALICE_UID,
    type: "SPIN",
    betAmount: 5,
    winAmount: winTotal,
    jackpotContribution: 0,
    jackpotPayout: 5420,
    reels: ["TIGER", "TIGER", "TIGER"],
    label: "GRAND JACKPOT! (+৳5670)",
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Spoofed payout amount (not matching poolCoins) fails
  const badBatch = aliceDb.batch();
  badBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 20000,
    totalSpins: 2,
    totalWon: 20000,
    biggestWin: 10000,
    updatedAt: now,
  });
  badBatch.update(aliceDb.collection("jackpots").doc("royal_grand"), {
    poolCoins: 5000,
    totalJackpotsWon: 2,
    lastWinnerUid: ALICE_UID,
    lastWinnerName: "Royal Player",
    lastWonAmount: 99999,
    lastWonAt: now,
    updatedAt: now,
  });
  await assertFails(badBatch.commit());
});

test("Daily 20 TK bonus and 50% virtual top-up (+150 TK) enforce cooldowns", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildWalletPayload(ALICE_UID))
  );

  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 120,
      dailyStreak: 1,
      lastDailyClaimAt: now,
      updatedAt: now,
    })
  );

  // Immediate second daily claim fails 24h cooldown
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 140,
      dailyStreak: 2,
      lastDailyClaimAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 50% virtual boost (+150 TK) succeeds once
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 270,
      lastTopUpAt: new Date(Date.now() - 400),
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Immediate second 50% boost fails 1h cooldown
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 420,
      lastTopUpAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Filtered spins list query succeeds for owner and denies non-owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("spins").orderBy("createdAt", "desc").limit(20).get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("spins").get()
  );
});
