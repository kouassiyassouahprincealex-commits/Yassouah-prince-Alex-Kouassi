const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_seller_123";
const BOB_UID = "bob_buyer_456";
const CHARLIE_UID = "charlie_other_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function validProductPayload(sellerId, overrides = {}) {
  const now = pastDate(5000);
  return {
    sellerId,
    sellerName: "Koffi Boutique",
    title: "Sac en cuir artisanal",
    description: "Magnifique sac fait main en cuir véritable avec bandoulière réglable.",
    category: "MODE",
    condition: "NEUF",
    price: 25000,
    stock: 3,
    location: "Abidjan, Cocody",
    status: "AVAILABLE",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validOrderPayload(buyerId, sellerId, productId, overrides = {}) {
  const now = pastDate(3000);
  return {
    buyerId,
    buyerName: "Bob Kouassi",
    sellerId,
    sellerName: "Koffi Boutique",
    productId,
    productTitle: "Sac en cuir artisanal",
    unitPrice: 25000,
    quantity: 2,
    totalPrice: 50000,
    deliveryAddress: "Plateau, Rue du Commerce, Abidjan",
    note: "Appeler à l'arrivée svp",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated user: cannot read or write products, orders, or favorites", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("status", "==", "AVAILABLE").get());
  await assertFails(
    unauthDb.collection("products").doc("prod_1").set(validProductPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("orders").where("buyerId", "==", BOB_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
});

test("Products: seller can create, update, and delete own product; ghost/id/future-ts rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const payload = validProductPayload(ALICE_UID);

  await assertSucceeds(aliceDb.collection("products").doc("prod_1").set(payload));

  // Partial update preserving createdAt and sellerId
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_1").update({
      price: 22000,
      stock: 2,
      updatedAt: pastDate(500),
    })
  );

  // Reject @DocumentId `id` inside body
  await assertFails(
    aliceDb.collection("products").doc("prod_2").set(
      validProductPayload(ALICE_UID, { id: "prod_2" })
    )
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("products").doc("prod_3").set(
      validProductPayload(ALICE_UID, { isFeatured: true })
    )
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("products").doc("prod_4").set(
      validProductPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("products").doc("prod_1").update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Cross-user update & delete rejected
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("products").doc("prod_1").update({
      price: 1,
      updatedAt: pastDate(100),
    })
  );
  await assertFails(bobDb.collection("products").doc("prod_1").delete());

  // Seller delete succeeds
  await assertSucceeds(aliceDb.collection("products").doc("prod_1").delete());
});

test("Products: filtered marketplace and seller queries succeed; unfiltered fails with SOLD item", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("products").doc("prod_avail").set(validProductPayload(ALICE_UID));
    await adminDb.collection("products").doc("prod_sold").set(
      validProductPayload(ALICE_UID, { status: "SOLD", stock: 0 })
    );
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Marketplace query: AVAILABLE products
  await assertSucceeds(
    bobDb.collection("products").where("status", "==", "AVAILABLE").get()
  );

  // Seller shop query: own products (including SOLD)
  await assertSucceeds(
    aliceDb.collection("products").where("sellerId", "==", ALICE_UID).get()
  );

  // Unfiltered query rejected for Bob because SOLD item exists
  await assertFails(bobDb.collection("products").get());
});

test("Orders: buyer creates valid order; price spoofing & cross-user reads fail; state transitions enforced", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("products").doc("prod_1").set(validProductPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Buyer cannot spoof unitPrice
  await assertFails(
    bobDb.collection("orders").doc("order_bad_price").set(
      validOrderPayload(BOB_UID, ALICE_UID, "prod_1", { unitPrice: 100, totalPrice: 200 })
    )
  );

  // Seller cannot order own product
  await assertFails(
    aliceDb.collection("orders").doc("order_self").set(
      validOrderPayload(ALICE_UID, ALICE_UID, "prod_1")
    )
  );

  // Valid order succeeds
  await assertSucceeds(
    bobDb.collection("orders").doc("order_1").set(
      validOrderPayload(BOB_UID, ALICE_UID, "prod_1")
    )
  );

  // PII isolation: Charlie cannot read or list
  await assertFails(charlieDb.collection("orders").doc("order_1").get());
  await assertFails(charlieDb.collection("orders").get());

  // Buyer and Seller filtered queries succeed
  await assertSucceeds(bobDb.collection("orders").where("buyerId", "==", BOB_UID).get());
  await assertSucceeds(aliceDb.collection("orders").where("sellerId", "==", ALICE_UID).get());

  // State shortcutting (PENDING -> DELIVERED) fails
  await assertFails(
    aliceDb.collection("orders").doc("order_1").update({
      status: "DELIVERED",
      updatedAt: pastDate(500),
    })
  );

  // Buyer cannot confirm order
  await assertFails(
    bobDb.collection("orders").doc("order_1").update({
      status: "CONFIRMED",
      updatedAt: pastDate(500),
    })
  );

  // Seller advances PENDING -> CONFIRMED -> SHIPPED -> DELIVERED
  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").update({
      status: "CONFIRMED",
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").update({
      status: "SHIPPED",
      updatedAt: pastDate(300),
    })
  );
  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").update({
      status: "DELIVERED",
      updatedAt: pastDate(200),
    })
  );

  // Terminal state lock: DELIVERED cannot be changed
  await assertFails(
    aliceDb.collection("orders").doc("order_1").update({
      status: "CANCELLED",
      updatedAt: pastDate(100),
    })
  );
});

test("Favorites: user can save and remove favorite for existing product; cross-user denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("products").doc("prod_1").set(validProductPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("favorites").doc("prod_1").set({
      productId: "prod_1",
      createdAt: pastDate(1000),
    })
  );

  // Non-existent product favorite denied
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("favorites").doc("missing_prod").set({
      productId: "missing_prod",
      createdAt: pastDate(1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("favorites").get()
  );

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("favorites").get()
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("favorites").doc("prod_1").delete()
  );
});
