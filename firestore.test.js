const { describe, it, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const {
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  serverTimestamp,
  Timestamp,
} = require("firebase/firestore");

const PROJECT_ID = "gen-lang-client-0768198272";
const DATABASE_ID = "ai-studio-android-fedprepa-a8b8857d-5e6f-4549-bfc4-7cd24e6d53e1";

let testEnv;

function validProfile(uid) {
  return {
    userId: uid,
    studentId: "stu_test_01",
    name: "Ayesha Khan",
    classLevel: 9,
    educationLevel: "Matric (SSC)",
    stream: "MATRIC_BIO",
    board: "FBISE",
    academicSession: "2026-2027",
    curriculumTrack: "REGULAR_NEW_SCHEME",
    selectedSubjectIds: ["phy_9", "chem_9", "bio_9"],
    preferredLanguage: "English",
    onboardingCompleted: true,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

function validResearch(uid, sessionId = "res_1") {
  return {
    userId: uid,
    researchSessionId: sessionId,
    studentId: "stu_test_01",
    classLevel: 9,
    board: "FBISE",
    academicSession: "2026-2027",
    curriculumName: "FBISE Inclusive Scheme of Studies 2024",
    curriculumVersion: "SSC-I Inclusive Scheme 2024 + Nov 2026 Revision",
    officialSourceUrl: "https://www.fbise.edu.pk/syllabus.php",
    sourcePublicationDate: "2026-11-16",
    applicableExamYear: "2027 Annual",
    verificationDate: "2026-12-02",
    subjectId: "phy_9",
    subjectName: "Physics",
    chapterId: "phy9_2",
    chapterName: "Kinematics",
    topicId: "phy9_2_t2",
    topicName: "Equations of Motion",
    topicOverview: "Kinematics equations for uniform acceleration.",
    verificationStatus: "VERIFIED",
    verificationSummary: "Verified against FBISE 2026-2027 SSC-I Physics syllabus.",
    bookmarkedSectionsCsv: "",
    fromUpload: false,
    clientCreatedAt: 1733100000000,
    clientUpdatedAt: 1733100000000,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

function validQuiz(uid, quizId = "quiz_1") {
  return {
    userId: uid,
    quizId,
    studentId: "stu_test_01",
    researchSessionId: "res_1",
    classLevel: 9,
    board: "FBISE",
    academicSession: "2026-2027",
    curriculumVersion: "SSC-I Inclusive Scheme 2024 + Nov 2026 Revision",
    subjectId: "phy_9",
    subjectName: "Physics",
    chapterId: "phy9_2",
    chapterName: "Kinematics",
    topicId: "phy9_2_t2",
    topicName: "Equations of Motion",
    title: "Equations of Motion • Practice Mode",
    difficulty: "Medium",
    quizMode: "Practice Mode",
    practiceScope: "TOPIC",
    questionCount: 10,
    timeLimitMinutes: 10,
    completionStatus: "NOT_STARTED",
    attemptCount: 0,
    clientCreatedAt: 1733100000000,
    clientUpdatedAt: 1733100000000,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

function validAttempt(uid, attemptId = "att_1") {
  return {
    userId: uid,
    attemptId,
    quizId: "quiz_1",
    studentId: "stu_test_01",
    researchSessionId: "res_1",
    classLevel: 9,
    academicSession: "2026-2027",
    curriculumVersion: "SSC-I Inclusive Scheme 2024 + Nov 2026 Revision",
    subjectId: "phy_9",
    subjectName: "Physics",
    chapterId: "phy9_2",
    chapterName: "Kinematics",
    topicId: "phy9_2_t2",
    topicName: "Equations of Motion",
    quizMode: "Practice Mode",
    difficulty: "Medium",
    status: "IN_PROGRESS",
    currentQuestionIndex: 0,
    totalQuestions: 10,
    correctCount: 0,
    incorrectCount: 0,
    skippedCount: 10,
    accuracyPercent: 0.0,
    durationSeconds: 0,
    remainingSeconds: 600,
    hasRecordedTiming: true,
    startedAtMillis: 1733100000000,
    submittedAtMillis: null,
    aiFeedbackJson: null,
    aiFeedbackStatus: "NONE",
    aiFeedbackError: null,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

describe("FedPrep AI Firestore Security Rules", () => {
  before(async () => {
    const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host,
        port: Number(portStr),
        rules: fs.readFileSync("firestore.rules", "utf8"),
      },
    });
  });

  after(async () => {
    if (testEnv) await testEnv.cleanup();
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  it("denies unauthenticated reads and writes", async () => {
    const unauthDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
    await assertFails(getDoc(doc(unauthDb, "users", "userA")));
    await assertFails(setDoc(doc(unauthDb, "users", "userA"), validProfile("userA")));
    await assertFails(getDocs(collection(unauthDb, "users")));
  });

  it("denies cross-user reads, writes, and user listing", async () => {
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = ctx.firestore(DATABASE_ID);
      await setDoc(doc(adminDb, "users", "userA"), validProfile("userA"));
      await setDoc(doc(adminDb, "users", "userA", "research_sessions", "res_1"), validResearch("userA"));
    });

    const userBDb = testEnv.authenticatedContext("userB").firestore(DATABASE_ID);
    await assertFails(getDoc(doc(userBDb, "users", "userA")));
    await assertFails(getDocs(collection(userBDb, "users")));
    await assertFails(getDocs(collection(userBDb, "users", "userA", "research_sessions")));
    await assertFails(setDoc(doc(userBDb, "users", "userA"), validProfile("userA")));
    await assertFails(deleteDoc(doc(userBDb, "users", "userA", "research_sessions", "res_1")));
  });

  it("allows owner to create and update profile with validation & immutable createdAt", async () => {
    const userADb = testEnv.authenticatedContext("userA").firestore(DATABASE_ID);
    const ref = doc(userADb, "users", "userA");

    await assertSucceeds(setDoc(ref, validProfile("userA")));
    const snap = await assertSucceeds(getDoc(ref));
    assert.equal(snap.data().classLevel, 9);

    await assertSucceeds(
      updateDoc(ref, {
        classLevel: 10,
        academicSession: "2027-2028",
        updatedAt: serverTimestamp(),
      })
    );

    await assertFails(
      updateDoc(ref, {
        createdAt: Timestamp.fromMillis(1000),
        updatedAt: serverTimestamp(),
      })
    );
    await assertFails(
      updateDoc(ref, {
        classLevel: 13,
        updatedAt: serverTimestamp(),
      })
    );
    await assertFails(
      updateDoc(ref, {
        board: "OTHER",
        updatedAt: serverTimestamp(),
      })
    );
  });

  it("allows owner research, quiz, questions, attempt, and preserves historical class/session immutability", async () => {
    const userADb = testEnv.authenticatedContext("userA").firestore(DATABASE_ID);

    await assertSucceeds(setDoc(doc(userADb, "users", "userA"), validProfile("userA")));
    await assertSucceeds(setDoc(doc(userADb, "users", "userA", "research_sessions", "res_1"), validResearch("userA")));
    await assertSucceeds(setDoc(doc(userADb, "users", "userA", "quizzes", "quiz_1"), validQuiz("userA")));
    await assertSucceeds(
      setDoc(doc(userADb, "users", "userA", "quizzes", "quiz_1", "questions", "q_1"), {
        userId: "userA",
        questionId: "q_1",
        quizId: "quiz_1",
        researchSessionId: "res_1",
        orderIndex: 0,
        subjectName: "Physics",
        chapterName: "Kinematics",
        topicName: "Equations of Motion",
        questionType: "Conceptual",
        statement: "First equation of motion is?",
        optionA: "vf = vi + at",
        optionB: "s = vt",
        optionC: "F = ma",
        optionD: "P = mv",
        correctOptionIndex: 0,
        explanation: "Definition of acceleration.",
        difficulty: "Easy",
        cognitiveSkill: "Remembering",
        sourceClassification: "Official-source-based",
        sourceReference: "https://www.fbise.edu.pk/syllabus.php",
        conceptTag: "First Equation",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );

    const attemptRef = doc(userADb, "users", "userA", "attempts", "att_1");
    await assertSucceeds(setDoc(attemptRef, validAttempt("userA")));

    await assertSucceeds(
      updateDoc(attemptRef, {
        status: "COMPLETED",
        correctCount: 8,
        incorrectCount: 2,
        skippedCount: 0,
        accuracyPercent: 80.0,
        submittedAtMillis: 1733100500000,
        updatedAt: serverTimestamp(),
      })
    );

    await assertFails(
      updateDoc(attemptRef, {
        classLevel: 10,
        updatedAt: serverTimestamp(),
      })
    );

    await assertFails(
      setDoc(doc(userADb, "users", "userA", "quizzes", "quiz_bad"), {
        ...validQuiz("userA", "quiz_bad"),
        questionCount: 51,
      })
    );
  });
});
