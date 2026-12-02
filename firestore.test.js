const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const STUDENT_1_UID = "student_uid_002";
const STUDENT_2_UID = "student_uid_003";
const ADMIN_EMAIL = "eneaspit@gmail.com";
const STUDENT_1_EMAIL = "aluno1@example.com";
const STUDENT_2_EMAIL = "aluno2@example.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(unauthDb.collection("users").doc(STUDENT_1_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb
      .collection("prescribed_routines")
      .where("studentId", "==", STUDENT_1_UID)
      .get()
  );
  await assertFails(
    unauthDb
      .collection("cloud_workout_logs")
      .where("studentId", "==", STUDENT_1_UID)
      .get()
  );
});

test("Single Exclusive Admin vs Standard Students: role lock & global student list isolation", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const student1Db = testEnv
    .authenticatedContext(STUDENT_1_UID, { email: STUDENT_1_EMAIL, email_verified: true })
    .firestore();
  const student2Db = testEnv
    .authenticatedContext(STUDENT_2_UID, { email: STUDENT_2_EMAIL, email_verified: true })
    .firestore();
  const created = pastDate(10000);

  // Admin registers as ADMIN
  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      displayName: "Eneas Admin",
      email: ADMIN_EMAIL,
      role: "ADMIN",
      inviteCode: "",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unverified email spoofing ADMIN_EMAIL cannot register ADMIN
  await assertFails(
    spoofAdminDb.collection("users").doc("spoof_uid").set({
      uid: "spoof_uid",
      displayName: "Fake Admin",
      email: ADMIN_EMAIL,
      role: "ADMIN",
      inviteCode: "",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Standard student CANNOT self-assign ADMIN or TRAINER
  await assertFails(
    student1Db.collection("users").doc(STUDENT_1_UID).set({
      uid: STUDENT_1_UID,
      displayName: "Aluno 1",
      email: STUDENT_1_EMAIL,
      role: "ADMIN",
      inviteCode: "",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    student1Db.collection("users").doc(STUDENT_1_UID).set({
      uid: STUDENT_1_UID,
      displayName: "Aluno 1",
      email: STUDENT_1_EMAIL,
      role: "TRAINER",
      inviteCode: "",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Standard students register strictly as STUDENT
  await assertSucceeds(
    student1Db.collection("users").doc(STUDENT_1_UID).set({
      uid: STUDENT_1_UID,
      displayName: "Aluno Joao",
      email: STUDENT_1_EMAIL,
      role: "STUDENT",
      inviteCode: "",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    student2Db.collection("users").doc(STUDENT_2_UID).set({
      uid: STUDENT_2_UID,
      displayName: "Aluna Maria",
      email: STUDENT_2_EMAIL,
      role: "STUDENT",
      inviteCode: "",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Student CANNOT escalate via update, list global users, read peer profile, or delete
  await assertFails(
    student1Db.collection("users").doc(STUDENT_1_UID).update({
      displayName: "Aluno Joao",
      email: STUDENT_1_EMAIL,
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(student1Db.collection("users").where("role", "==", "STUDENT").get());
  await assertFails(student1Db.collection("users").get());
  await assertFails(student1Db.collection("users").doc(STUDENT_2_UID).get());
  await assertFails(student1Db.collection("users").doc(STUDENT_1_UID).delete());

  // Admin CAN list all registered students and read any student profile
  await assertSucceeds(adminDb.collection("users").where("role", "==", "STUDENT").get());
  await assertSucceeds(adminDb.collection("users").doc(STUDENT_1_UID).get());
});

test("Admin remote prescription, student auto-reload & immutable cloud execution sync", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const student1Db = testEnv
    .authenticatedContext(STUDENT_1_UID, { email: STUDENT_1_EMAIL, email_verified: true })
    .firestore();
  const student2Db = testEnv
    .authenticatedContext(STUDENT_2_UID, { email: STUDENT_2_EMAIL, email_verified: true })
    .firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    student1Db.collection("users").doc(STUDENT_1_UID).set({
      uid: STUDENT_1_UID,
      displayName: "Aluno Joao",
      email: STUDENT_1_EMAIL,
      role: "STUDENT",
      inviteCode: "",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    student2Db.collection("users").doc(STUDENT_2_UID).set({
      uid: STUDENT_2_UID,
      displayName: "Aluna Maria",
      email: STUDENT_2_EMAIL,
      role: "STUDENT",
      inviteCode: "",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  const sampleExercise = {
    exerciseName: "Supino Reto",
    muscleGroup: "PEITO",
    exerciseType: "WEIGHT_REPS",
    orderIndex: 0,
    warmupSets: 2,
    targetSets: 4,
    targetReps: 10,
    targetWeightKg: 60.0,
    targetTimeSeconds: 0,
    targetRpe: 8.5,
    restBetweenSetsSeconds: 60,
    restAfterExerciseSeconds: 120,
    synergistMuscleGroups: "TRICEPS,DELTOIDE_ANTERIOR",
  };

  // Admin prescribes routine directly to any registered student (no manual link needed)
  await assertSucceeds(
    adminDb.collection("prescribed_routines").doc("routine_stu1").set({
      trainerId: ADMIN_UID,
      trainerName: "Eneas Admin",
      studentId: STUDENT_1_UID,
      studentName: "Aluno Joao",
      name: "Treino A - Peito",
      description: "Com aquecimento",
      restTimeSeconds: 60,
      restBetweenExercisesSeconds: 120,
      exercises: [sampleExercise],
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin edits routine
  await assertSucceeds(
    adminDb.collection("prescribed_routines").doc("routine_stu1").update({
      trainerName: "Eneas Admin",
      studentName: "Aluno Joao",
      name: "Treino A - Peito Pro",
      description: "Atualizado",
      restTimeSeconds: 90,
      restBetweenExercisesSeconds: 120,
      exercises: [sampleExercise],
      active: true,
      updatedAt: pastDate(500),
    })
  );

  // Admin reads all prescribed routines globally
  await assertSucceeds(adminDb.collection("prescribed_routines").get());

  // Student 1 reloads their own prescribed routines automatically
  await assertSucceeds(
    student1Db.collection("prescribed_routines").where("studentId", "==", STUDENT_1_UID).get()
  );

  // Student 2 CANNOT read Student 1's routine or list all routines; students CANNOT write/edit/delete
  await assertFails(student2Db.collection("prescribed_routines").doc("routine_stu1").get());
  await assertFails(student2Db.collection("prescribed_routines").get());
  await assertFails(
    student1Db.collection("prescribed_routines").doc("routine_stu1").update({
      name: "Hackeado",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    student1Db.collection("prescribed_routines").doc("stu_created").set({
      trainerId: STUDENT_1_UID,
      trainerName: "Aluno Joao",
      studentId: STUDENT_1_UID,
      studentName: "Aluno Joao",
      name: "Auto Prescricao",
      description: "",
      restTimeSeconds: 60,
      restBetweenExercisesSeconds: 120,
      exercises: [sampleExercise],
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Student 1 finishes workout -> syncs automatically to cloud_workout_logs (trainerId = "")
  const startMs = Date.now() - 1800000;
  const endMs = Date.now() - 1000;
  const logId = `${STUDENT_1_UID}_${startMs}_xyz999`;

  await assertSucceeds(
    student1Db.collection("cloud_workout_logs").doc(logId).set({
      studentId: STUDENT_1_UID,
      studentName: "Aluno Joao",
      trainerId: "",
      routineName: "Treino A - Peito Pro",
      prescribedRoutineId: "routine_stu1",
      startTimeMillis: startMs,
      endTimeMillis: endMs,
      durationSeconds: 1800,
      totalVolumeKg: 2400.0,
      totalCompletedSets: 4,
      totalExercises: 1,
      averageRpe: 8.5,
      exercises: [
        {
          exerciseName: "Supino Reto",
          muscleGroup: "PEITO",
          exerciseType: "WEIGHT_REPS",
          notes: "Bom treino",
          sets: [
            {
              setNumber: 1,
              setType: "WARMUP",
              weightKg: 30.0,
              reps: 10,
              timeSeconds: 0,
              completed: true,
            },
            {
              setNumber: 1,
              setType: "NORMAL",
              weightKg: 60.0,
              reps: 10,
              timeSeconds: 0,
              rpe: 8.5,
              completed: true,
            },
          ],
        },
      ],
      createdAt: pastDate(500),
    })
  );

  // Student cannot spoof another student's log or mutate/delete logs
  await assertFails(
    student2Db.collection("cloud_workout_logs").doc("spoof_log").set({
      studentId: STUDENT_1_UID,
      studentName: "Aluno Joao",
      trainerId: "",
      routineName: "Treino Fake",
      prescribedRoutineId: "",
      startTimeMillis: startMs,
      endTimeMillis: endMs,
      durationSeconds: 600,
      totalVolumeKg: 0.0,
      totalCompletedSets: 1,
      totalExercises: 1,
      exercises: [],
      createdAt: pastDate(500),
    })
  );
  await assertFails(student1Db.collection("cloud_workout_logs").doc(logId).update({ totalVolumeKg: 9999.0 }));
  await assertFails(student1Db.collection("cloud_workout_logs").doc(logId).delete());
  await assertFails(student2Db.collection("cloud_workout_logs").doc(logId).get());
  await assertFails(student2Db.collection("cloud_workout_logs").get());

  // Admin can query ALL students' cloud workout logs; Student 1 can query their own logs
  await assertSucceeds(adminDb.collection("cloud_workout_logs").get());
  await assertSucceeds(
    student1Db.collection("cloud_workout_logs").where("studentId", "==", STUDENT_1_UID).get()
  );

  // Admin can delete prescribed routine
  await assertFails(student1Db.collection("prescribed_routines").doc("routine_stu1").delete());
  await assertSucceeds(adminDb.collection("prescribed_routines").doc("routine_stu1").delete());
});
