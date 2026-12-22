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
const ROOM_CODE = "A7K92P";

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

function sampleProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Ahaan_Driver",
    avatarIndex: 1,
    level: 1,
    xp: 0,
    coins: 15000,
    distanceKm: 0.0,
    missionsCompleted: 0,
    selectedVehicleId: "scorpio_classic",
    ownedVehicleIds: ["scorpio_classic", "alto_800"],
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleVehicle(uid, vehicleId, ts) {
  return {
    userId: uid,
    vehicleId,
    paintHex: "#E63228",
    finish: "METALLIC",
    rimStyle: 0,
    interiorTrim: 0,
    plateText: "DL01AX007",
    engineLv: 1,
    brakeLv: 1,
    handlingLv: 1,
    suspensionLv: 1,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users are denied all profile and room operations", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, ts)));
  await assertFails(db.collection("rooms").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("rooms").doc(ROOM_CODE).get());
});

test("User profile enforces ownership, schema keys, and createdAt immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(sampleProfile(ALICE_UID, ts)));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 999999, updatedAt: new Date(Date.now() - 1000) }));

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 12000,
      xp: 200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow ghost field on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...sampleProfile(BOB_UID, ts),
      isAdmin: true,
    })
  );
});

test("Vehicle customization and duplicate mission reward guard work", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("scorpio_classic").set(
      sampleVehicle(ALICE_UID, "scorpio_classic", ts)
    )
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("scorpio_classic").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRecords").doc("city_drive_1").set({
      userId: ALICE_UID,
      missionId: "city_drive_1",
      stars: 3,
      bestTimeSec: 65.5,
      rewardClaimed: true,
      rewardAmount: 2000,
      completionsCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject flipping rewardClaimed back to false
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRecords").doc("city_drive_1").update({
      rewardClaimed: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject deleting mission record
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRecords").doc("city_drive_1").delete()
  );
});

test("Multiplayer rooms validate 6-char codes, public list query, join/leave, and telemetry sync", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Reject invalid room code
  await assertFails(
    aliceDb.collection("rooms").doc("bad").set({
      roomCode: "bad",
      hostUid: ALICE_UID,
      hostName: "Ahaan",
      visibility: "PUBLIC",
      status: "WAITING",
      weather: "SUNNY",
      maxPlayers: 8,
      memberUids: [ALICE_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create valid public room
  await assertSucceeds(
    aliceDb.collection("rooms").doc(ROOM_CODE).set({
      roomCode: ROOM_CODE,
      hostUid: ALICE_UID,
      hostName: "Ahaan",
      visibility: "PUBLIC",
      status: "WAITING",
      weather: "SUNNY",
      maxPlayers: 8,
      memberUids: [ALICE_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered public list succeeds; unfiltered list fails
  await assertSucceeds(bobDb.collection("rooms").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("rooms").get());

  // Bob joins room
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob creates player telemetry doc inside room
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(BOB_UID).set({
      playerId: BOB_UID,
      roomCode: ROOM_CODE,
      memberUids: [ALICE_UID, BOB_UID],
      displayName: "ProRacer",
      vehicleId: "thar_4x4",
      paintHex: "#1E88E5",
      plateText: "MH12PR01",
      x: 0.0,
      y: 0.0,
      z: 10.0,
      heading: 0.0,
      speed: 25.0,
      steer: 0.0,
      lightsOn: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Member query with array-contains succeeds
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_CODE).collection("players").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Host starts race; non-host cannot start race
  await assertFails(
    bobDb.collection("rooms").doc(ROOM_CODE).update({
      status: "RACING",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc(ROOM_CODE).update({
      status: "RACING",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
