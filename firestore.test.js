const { describe, it, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-fedprepa-a8b8857d-5e6f-4549-bfc4-7cd24e6d53e1";

let testEnv;

function recentDate() {
  return new Date(Date.now() - 2000);
}

function validProfile(uid) {
  const ts = recentDate();
  return {
    userId: uid,
    studentId: "stu_test_01",
    name: "Ayesha Khan",
    email: "ayesha@example.com",
    photoUrl: "https://example.com/avatar.png",
    classLevel: 9,
    educationLevel: "Matric (SSC)",
    stream: "MATRIC_BIO",
    board: "FBISE",
    academicSession: "2026-2027",
    curriculumTrack: "REGULAR_NEW_SCHEME",
    selectedSubjectIds: ["phy_9", "chem_9", "bio_9"],
    preferredLanguage: "English",
    onboardingCompleted: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validResearch(uid, sessionId = "res_1") {
  const ts = recentDate();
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
    createdAt: ts,
    updatedAt: ts,
  };
}

function validQuiz(uid, quizId = "quiz_1") {
  const ts = recentDate();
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
    createdAt: ts,
    updatedAt: ts,
  };
}

function validAttempt(uid, attemptId = "att_1") {
  const ts = recentDate();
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
    createdAt: ts,
    updatedAt: ts,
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
    await assertFails(unauthDb.collection("users").doc("userA").get());
    await assertFails(unauthDb.collection("users").doc("userA").set(validProfile("userA")));
    await assertFails(unauthDb.collection("users").get());
  });

  it("denies cross-user reads, writes, and user listing", async () => {
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      const adminDb = ctx.firestore(DATABASE_ID);
      await adminDb.collection("users").doc("userA").set(validProfile("userA"));
      await adminDb.collection("users").doc("userA").collection("research_sessions").doc("res_1").set(validResearch("userA"));
    });

    const userBDb = testEnv.authenticatedContext("userB").firestore(DATABASE_ID);
    await assertFails(userBDb.collection("users").doc("userA").get());
    await assertFails(userBDb.collection("users").get());
    await assertFails(userBDb.collection("users").doc("userA").collection("research_sessions").get());
    await assertFails(userBDb.collection("users").doc("userA").set(validProfile("userA")));
    await assertFails(userBDb.collection("users").doc("userA").collection("research_sessions").doc("res_1").delete());
  });

  it("allows owner to create and update profile with email/photoUrl & immutable createdAt", async () => {
    const userADb = testEnv.authenticatedContext("userA").firestore(DATABASE_ID);
    const ref = userADb.collection("users").doc("userA");

    await assertSucceeds(ref.set(validProfile("userA")));
    const snap = await assertSucceeds(ref.get());
    assert.equal(snap.data().classLevel, 9);
    assert.equal(snap.data().email, "ayesha@example.com");

    await assertSucceeds(
      ref.update({
        classLevel: 10,
        academicSession: "2027-2028",
        email: "ayesha.updated@example.com",
        updatedAt: recentDate(),
      })
    );

    await assertFails(
      ref.update({
        createdAt: new Date(1000),
        updatedAt: recentDate(),
      })
    );
    await assertFails(
      ref.update({
        classLevel: 13,
        updatedAt: recentDate(),
      })
    );
    await assertFails(
      ref.update({
        board: "OTHER",
        updatedAt: recentDate(),
      })
    );
    await assertFails(
      ref.update({
        updatedAt: new Date(Date.now() + 60000),
      })
    );
  });

  it("allows owner research, quiz, questions, attempt, responses, and preserves historical class/session immutability", async () => {
    const userADb = testEnv.authenticatedContext("userA").firestore(DATABASE_ID);
    const ts = recentDate();

    await assertSucceeds(userADb.collection("users").doc("userA").set(validProfile("userA")));
    await assertSucceeds(userADb.collection("users").doc("userA").collection("research_sessions").doc("res_1").set(validResearch("userA")));
    await assertSucceeds(userADb.collection("users").doc("userA").collection("quizzes").doc("quiz_1").set(validQuiz("userA")));
    await assertSucceeds(
      userADb.collection("users").doc("userA").collection("quizzes").doc("quiz_1").collection("questions").doc("q_1").set({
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
        createdAt: ts,
        updatedAt: ts,
      })
    );

    const attemptRef = userADb.collection("users").doc("userA").collection("attempts").doc("att_1");
    await assertSucceeds(attemptRef.set(validAttempt("userA")));

    await assertSucceeds(
      attemptRef.update({
        status: "COMPLETED",
        correctCount: 8,
        incorrectCount: 2,
        skippedCount: 0,
        accuracyPercent: 80.0,
        submittedAtMillis: 1733100500000,
        updatedAt: recentDate(),
      })
    );

    await assertSucceeds(
      attemptRef.collection("responses").doc("att_1_q_1").set({
        userId: "userA",
        responseId: "att_1_q_1",
        attemptId: "att_1",
        questionId: "q_1",
        selectedOptionIndex: 0,
        markedForReview: false,
        timeSpentSeconds: 12,
        correctSnapshot: true,
        createdAt: ts,
        updatedAt: ts,
      })
    );

    await assertFails(
      attemptRef.update({
        classLevel: 10,
        updatedAt: recentDate(),
      })
    );

    await assertFails(
      userADb.collection("users").doc("userA").collection("quizzes").doc("quiz_bad").set({
        ...validQuiz("userA", "quiz_bad"),
        questionCount: 51,
      })
    );
  });
});
