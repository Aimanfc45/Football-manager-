const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_fm_123";
const BOB_UID = "bob_fm_456";
const CAREER_ID = "main";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCareer(ts) {
  return {
    clubId: "garuda_fc",
    clubName: "Garuda FC",
    clubShort: "GRD",
    clubColorHex: "#1ED760",
    managerName: "Budi Santoso",
    season: 1,
    currentMatchday: 1,
    totalMatchdays: 18,
    budgetM: 45.0,
    reputation: 78,
    formation: "4-3-3",
    mentality: "BALANCED",
    pressing: "MEDIUM",
    passingStyle: "MIXED",
    seasonStatus: "ACTIVE",
    lastTrainingMatchday: 0,
    trophies: 0,
    winsTotal: 0,
    drawsTotal: 0,
    lossesTotal: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPlayer(ts) {
  return {
    name: "Rizky Pratama",
    position: "FWD",
    overall: 79,
    pace: 84,
    shooting: 80,
    passing: 73,
    defending: 42,
    stamina: 95,
    morale: 85,
    age: 24,
    marketValueM: 12.5,
    wageK: 45,
    starter: true,
    captain: true,
    injuredMatches: 0,
    goals: 0,
    assists: 0,
    yellowCards: 0,
    apps: 0,
    jerseyNumber: 9,
    pitchSlot: 9,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write careers or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("careers").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("careers")
      .doc(CAREER_ID)
      .set(validCareer(ts))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("careers")
      .doc(CAREER_ID)
      .collection("players")
      .get()
  );
});

test("Owner can create, list, and partially update career and players", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  const careerRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("careers")
    .doc(CAREER_ID);

  await assertSucceeds(careerRef.set(validCareer(created)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("careers").get()
  );

  // Partial update changing tactics & budget
  await assertSucceeds(
    careerRef.update({
      formation: "4-2-3-1",
      mentality: "ATTACKING",
      budgetM: 40.5,
      updatedAt: updated,
    })
  );

  // Player CRUD
  const playerRef = careerRef.collection("players").doc("p_001");
  await assertSucceeds(playerRef.set(validPlayer(created)));
  await assertSucceeds(careerRef.collection("players").get());
  await assertSucceeds(
    playerRef.update({
      stamina: 82,
      goals: 1,
      apps: 1,
      updatedAt: updated,
    })
  );

  // Standings CRUD
  const standingRef = careerRef.collection("standings").doc("garuda_fc");
  await assertSucceeds(
    standingRef.set({
      clubName: "Garuda FC",
      shortName: "GRD",
      colorHex: "#1ED760",
      strength: 78,
      played: 0,
      won: 0,
      drawn: 0,
      lost: 0,
      goalsFor: 0,
      goalsAgainst: 0,
      points: 0,
      userClub: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    standingRef.update({
      played: 1,
      won: 1,
      goalsFor: 2,
      goalsAgainst: 0,
      points: 3,
      updatedAt: updated,
    })
  );

  // Matches create succeeds, update denied (immutable history)
  const matchRef = careerRef.collection("matches").doc("s1_m1");
  await assertSucceeds(
    matchRef.set({
      season: 1,
      matchday: 1,
      homeClubId: "garuda_fc",
      homeName: "Garuda FC",
      awayClubId: "persatuan_bdg",
      awayName: "Persatuan Bandung",
      homeGoals: 2,
      awayGoals: 0,
      possessionHome: 56,
      shotsHome: 14,
      shotsAway: 6,
      manOfTheMatch: "Rizky Pratama",
      events: ["12' GOL! Rizky Pratama mencetak gol pembuka."],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(matchRef.update({ homeGoals: 5 }));

  // Transfers CRUD
  const transferRef = careerRef.collection("transfers").doc("t_001");
  await assertSucceeds(
    transferRef.set({
      name: "Dimas Kurniawan",
      clubOrigin: "Bintang Surabaya",
      position: "MID",
      overall: 80,
      pace: 78,
      shooting: 74,
      passing: 83,
      defending: 70,
      age: 23,
      askingPriceM: 14.0,
      wageK: 52,
      sold: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(transferRef.update({ sold: true, updatedAt: updated }));
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const ts = new Date(Date.now() - 5000);
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("careers")
      .doc(CAREER_ID)
      .set(validCareer(ts));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobCareerRef = aliceDb
    .collection("users")
    .doc(BOB_UID)
    .collection("careers")
    .doc(CAREER_ID);

  await assertFails(bobCareerRef.get());
  await assertFails(
    bobCareerRef.update({ budgetM: 999.0, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(bobCareerRef.delete());
});

test("Rejects ghost @DocumentId 'id' field, future timestamps, immutable createdAt change, and invalid enum", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const careerRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("careers")
    .doc(CAREER_ID);

  // Ghost 'id' key rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("careers")
      .doc("career_with_id")
      .set({ ...validCareer(created), id: "career_with_id" })
  );

  // Future timestamp rejected
  const future = new Date(Date.now() + 60000);
  await assertFails(careerRef.set(validCareer(future)));

  // Create valid career first
  await assertSucceeds(careerRef.set(validCareer(created)));

  // Immutable createdAt mutation rejected
  await assertFails(
    careerRef.update({
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid formation enum rejected
  await assertFails(
    careerRef.update({
      formation: "1-1-8",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
