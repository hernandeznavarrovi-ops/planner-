const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_planner_1";
const BOB_UID = "bob_planner_2";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any planner collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      userId: ALICE_UID,
      title: "Unauthorized",
      date: "2026-12-16",
      priority: "HIGH",
      completed: false,
      scope: "DAILY",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile: owner create/update succeeds; cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Valeria",
      welcomeMessage: "Hoy es un buen día para brillar",
      bio: "Diseño y bienestar",
      motivationalQuote: "Paso a paso.",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      welcomeMessage: "Nuevo mensaje inspirador",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hack" }));

  // Ghost field / immutable field tampering denied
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
});

test("Subcollections: tasks, events, habits, goals, transactions, budgets, journal, notes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 10000);

  // Tasks
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Revisar agenda semanal",
      date: "2026-12-16",
      timeSlot: "09:00",
      priority: "HIGH",
      completed: false,
      scope: "DAILY",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get());

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_2").set({
      id: "task_2",
      userId: ALICE_UID,
      title: "Invalid",
      date: "2026-12-16",
      priority: "LOW",
      completed: false,
      scope: "DAILY",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_3").set({
      userId: ALICE_UID,
      title: "Future",
      date: "2026-12-16",
      priority: "LOW",
      completed: false,
      scope: "DAILY",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user subcollection isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").delete());

  // Events
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("events").doc("ev_1").set({
      userId: ALICE_UID,
      title: "Cita médica",
      date: "2026-12-18",
      startTime: "10:30",
      endTime: "11:30",
      category: "Salud",
      colorHex: "#D89A9E",
      important: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Goals
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Ahorrar fondo de emergencia",
      category: "Finanzas",
      deadline: "2027-06-30",
      steps: ["Abrir cuenta", "Automatizar depósito"],
      doneStepIndices: [0],
      progressPercent: 50,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Habits
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").set({
      userId: ALICE_UID,
      name: "Meditación matutina",
      category: "Mindfulness",
      targetDaysPerWeek: 7,
      completedDates: ["2026-12-16"],
      colorHex: "#C9A89A",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Finance Transactions & Budgets
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      title: "Salario",
      amount: 2500.5,
      txType: "INCOME",
      category: "Ingreso",
      date: "2026-12-16",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("bud_1").set({
      userId: ALICE_UID,
      category: "Alimentación",
      monthKey: "2026-12",
      limitAmount: 450,
      savingsGoal: 300,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Wellness, SelfCare, Meals, Shopping, Study, Career, Trips, Books, Journal, Gratitude, Notes, Vision
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wellnessLogs").doc("2026-12-16").set({
      userId: ALICE_UID,
      date: "2026-12-16",
      waterGlasses: 6,
      waterGoal: 8,
      sleepHours: 7.5,
      exerciseMinutes: 35,
      exerciseType: "Pilates",
      healthyHabits: ["Sin azúcar"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meals").doc("meal_1").set({
      userId: ALICE_UID,
      date: "2026-12-16",
      mealType: "BREAKFAST",
      name: "Avena con frutos rojos",
      ingredients: ["Avena", "Arándanos", "Leche de almendras"],
      savedRecipe: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("shoppingItems").doc("shop_1").set({
      userId: ALICE_UID,
      name: "Arándanos",
      category: "Frutas",
      quantity: "1 caja",
      listName: "Supermercado",
      purchased: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyItems").doc("st_1").set({
      userId: ALICE_UID,
      subject: "Diseño UX",
      itemType: "EXAM",
      title: "Examen final",
      dueDate: "2026-12-20",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("careerItems").doc("car_1").set({
      userId: ALICE_UID,
      itemType: "APPLICATION",
      title: "Product Designer",
      companyOrContext: "Studio Bloom",
      status: "APPLIED",
      date: "2026-12-16",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trips").doc("tr_1").set({
      userId: ALICE_UID,
      destination: "Kyoto, Japón",
      status: "DREAM",
      budget: 3000,
      spent: 0,
      itinerary: ["Templo Kinkaku-ji"],
      packingList: ["Pasaporte", "Cámara"],
      packedItems: ["Pasaporte"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("bk_1").set({
      userId: ALICE_UID,
      title: "Hábitos Atómicos",
      author: "James Clear",
      status: "READING",
      totalPages: 320,
      currentPage: 120,
      rating: 5,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("journalEntries").doc("jn_1").set({
      userId: ALICE_UID,
      title: "Reflexión de invierno",
      content: "Me siento en paz y enfocada en mis proyectos.",
      date: "2026-12-16",
      mood: "Serena",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gratitudeEntries").doc("gr_1").set({
      userId: ALICE_UID,
      date: "2026-12-16",
      item1: "Mi familia",
      item2: "Un café calientito",
      item3: "Salud y energía",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("nt_1").set({
      userId: ALICE_UID,
      title: "Ideas de contenido",
      content: "Organizar tablero semanal",
      category: "Creatividad",
      pinned: true,
      colorHex: "#F7EAE8",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("visionItems").doc("vis_1").set({
      userId: ALICE_UID,
      title: "Estudio luminoso",
      quote: "Crea la vida que amas",
      category: "Estilo de vida",
      imageSource: "preset:vision_placeholder",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyReflections").doc("2026-12-16").set({
      userId: ALICE_UID,
      date: "2026-12-16",
      topPriorities: ["Terminar presentación"],
      notes: "Buen ritmo hoy",
      gratitude: "Apoyo del equipo",
      rating: 5,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("periodPlans").doc("pp_1").set({
      userId: ALICE_UID,
      periodType: "YEARLY",
      periodKey: "2026",
      title: "Completar certificación profesional",
      category: "Carrera",
      completed: false,
      achievement: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("selfCare").doc("sc_1").set({
      userId: ALICE_UID,
      title: "Mascarilla facial y té de manzanilla",
      routineType: "EVENING",
      favorite: true,
      moodScore: 5,
      completedDates: ["2026-12-16"],
      createdAt: now,
      updatedAt: now,
    })
  );
});
