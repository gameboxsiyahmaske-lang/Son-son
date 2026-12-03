const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_789";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("appointments").where("shopId", "==", "raks_main").get()
  );
  await assertFails(
    unauthDb.collection("staff").where("shopId", "==", "raks_main").get()
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Private user profile: owner can read/write, other users cannot", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Ahmet Yılmaz",
      phone: "05551112233",
      preferredHairStyle: "Fade",
      preferredBeardStyle: "Ustura tıraşı",
      visitCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Shared appointments & slot locks: Kotlin queries succeed, cross-user cancel fails, ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Alice creates appointment (mirrors Kotlin payload, NO @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("appointments").doc("appt_1").set({
      shopId: "raks_main",
      userId: ALICE_UID,
      customerName: "Ahmet Yılmaz",
      serviceId: "full_care",
      serviceName: "Komple Bakım (Saç + Sakal)",
      priceTl: 400,
      durationMinutes: 45,
      hairStyle: "Fade",
      beardStyle: "Ustura tıraşı",
      staffId: "recep",
      staffName: "Recep",
      dateIso: "2026-12-03",
      timeSlot: "20:00",
      startEpochMillis: Date.now() + 7200000,
      status: "CONFIRMED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("slot_locks").doc("recep_2026-12-03_2000").set({
      shopId: "raks_main",
      userId: ALICE_UID,
      appointmentId: "appt_1",
      customerName: "Ahmet Yılmaz",
      staffId: "recep",
      dateIso: "2026-12-03",
      timeSlot: "20:00",
      status: "CONFIRMED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob can list shared appointments with shopId filter (to see occupied slots & names)
  await assertSucceeds(
    bobDb.collection("appointments").where("shopId", "==", "raks_main").get()
  );

  // Unfiltered query on appointments must fail
  await assertFails(bobDb.collection("appointments").get());

  // Bob cannot cancel Alice's appointment or hijack lock
  await assertFails(
    bobDb.collection("appointments").doc("appt_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("slot_locks").doc("recep_2026-12-03_2000").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow update / extra ID field rejected
  await assertFails(
    aliceDb.collection("appointments").doc("appt_2").set({
      id: "appt_2",
      shopId: "raks_main",
      userId: ALICE_UID,
      customerName: "Ahmet Yılmaz",
      serviceId: "haircut",
      serviceName: "Saç Kesimi",
      priceTl: 300,
      durationMinutes: 30,
      hairStyle: "Fade",
      beardStyle: "—",
      staffId: "recep",
      staffName: "Recep",
      dateIso: "2026-12-03",
      timeSlot: "21:00",
      startEpochMillis: Date.now() + 7200000,
      status: "CONFIRMED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice cancels her own appointment, freeing slot lock for Bob to rebook
  await assertSucceeds(
    aliceDb.collection("appointments").doc("appt_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("slot_locks").doc("recep_2026-12-03_2000").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: Alice cannot re-open a CANCELLED appointment
  await assertFails(
    aliceDb.collection("appointments").doc("appt_1").update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob can now rebook the freed slot lock
  await assertSucceeds(
    bobDb.collection("slot_locks").doc("recep_2026-12-03_2000").update({
      userId: BOB_UID,
      appointmentId: "appt_bob",
      customerName: "Mehmet Demir",
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Email spoofing test & Admin privileges on shop_settings and staff", async () => {
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: "sinasitokerr.is@gmail.com",
      email_verified: false,
    })
    .firestore();
  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "sinasitokerr.is@gmail.com",
      email_verified: true,
    })
    .firestore();
  const now = new Date(Date.now() - 1000);

  // Unverified email spoof must fail
  await assertFails(
    spoofedAdminDb.collection("shop_settings").doc("raks_main").set({
      shopId: "raks_main",
      announcement: "Spoofed!",
      shopOpen: false,
      updatedByUid: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified admin succeeds
  await assertSucceeds(
    verifiedAdminDb.collection("shop_settings").doc("raks_main").set({
      shopId: "raks_main",
      announcement: "Bugün açığız, çay ikramımızdır.",
      shopOpen: true,
      updatedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Staff photo upload & barber_blocks permissions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "sinasitokerr.is@gmail.com",
      email_verified: true,
    })
    .firestore();
  const now = new Date(Date.now() - 1000);

  // Alice adds a staff member with photoBase64
  await assertSucceeds(
    aliceDb.collection("staff").doc("staff_emre").set({
      shopId: "raks_main",
      name: "Emre Kaya",
      role: "Fade Uzmanı",
      workingHours: "10:00 - 22:00",
      photoBase64: "dGVzdF9waG90bw==",
      active: true,
      createdByUid: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can read staff list with shopId filter
  await assertSucceeds(
    bobDb.collection("staff").where("shopId", "==", "raks_main").get()
  );

  // Bob cannot modify Alice's staff member, but Admin can
  await assertFails(
    bobDb.collection("staff").doc("staff_emre").update({
      photoBase64: "hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    verifiedAdminDb.collection("staff").doc("staff_emre").update({
      photoBase64: "bmV3X3Bob3Rv",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Only Admin can create/delete barber_blocks
  await assertFails(
    bobDb.collection("barber_blocks").doc("blk_staff_emre_2026-12-03_1300").set({
      shopId: "raks_main",
      staffId: "staff_emre",
      staffName: "Emre Kaya",
      dateIso: "2026-12-03",
      timeSlot: "13:00",
      reason: "Mola",
      createdByUid: BOB_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    verifiedAdminDb.collection("barber_blocks").doc("blk_staff_emre_2026-12-03_1300").set({
      shopId: "raks_main",
      staffId: "staff_emre",
      staffName: "Emre Kaya",
      dateIso: "2026-12-03",
      timeSlot: "13:00",
      reason: "Öğle Molası",
      createdByUid: ADMIN_UID,
      createdAt: now,
    })
  );
});

test("Signed-in users can get non-existent shop_settings, slot_locks, and barber_blocks without PERMISSION_DENIED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(aliceDb.collection("shop_settings").doc("raks_main").get());
  await assertSucceeds(aliceDb.collection("slot_locks").doc("recep_2026-12-03_1500").get());
  await assertSucceeds(aliceDb.collection("barber_blocks").doc("blk_recep_2026-12-03_1500").get());

  await assertFails(unauthDb.collection("shop_settings").doc("raks_main").get());
});

test("Customer reviews: valid create/list succeed, invalid rating or cross-user delete fails, admin can moderate", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "sinasitokerr.is@gmail.com",
      email_verified: true,
    })
    .firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("reviews").where("shopId", "==", "raks_main").get()
  );

  await assertSucceeds(
    aliceDb.collection("reviews").doc("rev_1").set({
      shopId: "raks_main",
      userId: ALICE_UID,
      authorName: "Ahmet Yılmaz",
      rating: 5,
      comment: "Çok özenli kesim ve tertemiz bir salon.",
      staffName: "Recep",
      serviceName: "Saç Sakal Kesimi",
      redirectedToGoogle: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid rating (out of 1..5) rejected
  await assertFails(
    aliceDb.collection("reviews").doc("rev_bad_rating").set({
      shopId: "raks_main",
      userId: ALICE_UID,
      authorName: "Ahmet Yılmaz",
      rating: 6,
      comment: "Harika",
      redirectedToGoogle: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Spoofed userId rejected
  await assertFails(
    bobDb.collection("reviews").doc("rev_spoof").set({
      shopId: "raks_main",
      userId: ALICE_UID,
      authorName: "Bob",
      rating: 4,
      comment: "Sahte kullanıcı kimliği testi",
      redirectedToGoogle: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // List scoped by shopId succeeds
  await assertSucceeds(
    bobDb.collection("reviews").where("shopId", "==", "raks_main").get()
  );

  // Bob cannot delete Alice's review, Admin can
  await assertFails(bobDb.collection("reviews").doc("rev_1").delete());
  await assertSucceeds(verifiedAdminDb.collection("reviews").doc("rev_1").delete());
});

test("Manual walk-in & phone customer entries and app update version metadata", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const staffDb = testEnv
    .authenticatedContext("staff_uid_1", {
      email: "recep.usta@example.com",
      email_verified: true,
    })
    .firestore();
  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "sinasitokerr.is@gmail.com",
      email_verified: true,
    })
    .firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    verifiedAdminDb.collection("staff").doc("recep").set({
      shopId: "raks_main",
      name: "Recep",
      role: "Usta",
      workingHours: "09:00 - 22:00",
      email: "recep.usta@example.com",
      active: true,
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Assigned staff can log an instant COMPLETED manual walk-in customer
  await assertSucceeds(
    staffDb.collection("appointments").doc("manual_walkin_1").set({
      shopId: "raks_main",
      userId: "staff_uid_1",
      customerName: "Mehmet Kaya",
      customerPhone: "05552223344",
      serviceId: "haircut",
      serviceName: "Saç Kesimi",
      priceTl: 300,
      durationMinutes: 30,
      hairStyle: "—",
      beardStyle: "—",
      staffId: "recep",
      staffName: "Recep",
      dateIso: "2026-12-03",
      timeSlot: "14:00",
      startEpochMillis: Date.now() - 60000,
      bookingSource: "MANUAL",
      createdByUid: "staff_uid_1",
      status: "COMPLETED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular customer cannot create a pre-completed MANUAL appointment
  await assertFails(
    aliceDb.collection("appointments").doc("manual_fake").set({
      shopId: "raks_main",
      userId: ALICE_UID,
      customerName: "Alice Fake",
      serviceId: "haircut",
      serviceName: "Saç Kesimi",
      priceTl: 300,
      durationMinutes: 30,
      hairStyle: "—",
      beardStyle: "—",
      staffId: "recep",
      staffName: "Recep",
      dateIso: "2026-12-03",
      timeSlot: "15:00",
      startEpochMillis: Date.now() - 60000,
      bookingSource: "MANUAL",
      createdByUid: ALICE_UID,
      status: "COMPLETED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can save version metadata for in-app update banner
  await assertSucceeds(
    verifiedAdminDb.collection("shop_settings").doc("raks_main").set({
      shopId: "raks_main",
      announcement: "Açığız",
      shopOpen: true,
      latestVersionCode: 2,
      latestVersionName: "1.1",
      updateNotes: "Manuel müşteri ekleme ve kesim raporu eklendi.",
      updatedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Dynamic admin removal revokes founder admin access and shopAddress can be updated", async () => {
  const founderDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "sinasitokerr.is@gmail.com",
      email_verified: true,
    })
    .firestore();
  const secondAdminDb = testEnv
    .authenticatedContext("second_admin_uid", {
      email: "gameboxsiyahmaske@gmail.com",
      email_verified: true,
    })
    .firestore();
  const now = new Date(Date.now() - 1000);

  // Founder removes themselves / is removed leaving only second admin, and updates shopAddress
  await assertSucceeds(
    founderDb.collection("shop_settings").doc("raks_main").set({
      shopId: "raks_main",
      announcement: "Yeni şube adresimizle hizmetinizdeyiz.",
      shopOpen: true,
      shopAddress: "Yeni Mah. İnönü Cad. No: 88, İstanbul",
      adminEmails: ["gameboxsiyahmaske@gmail.com"],
      updatedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Removed founder can no longer modify shop_settings
  await assertFails(
    founderDb.collection("shop_settings").doc("raks_main").update({
      shopAddress: "Yetkisiz Değişiklik",
      updatedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Remaining admin CAN update shopAddress
  await assertSucceeds(
    secondAdminDb.collection("shop_settings").doc("raks_main").update({
      shopAddress: "Cumhuriyet Mah. 100. Yıl Bulv. No: 12",
      updatedByUid: "second_admin_uid",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});




