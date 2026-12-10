const { test, describe, before, after } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("/usr/local/lib/node_modules/@firebase/rules-unit-testing");
const {
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  query,
  where,
  serverTimestamp,
} = require("/usr/local/lib/node_modules/@firebase/rules-unit-testing/node_modules/firebase/firestore");

const PROJECT_ID = "gen-lang-client-0633734031";
const DATABASE_ID = "ai-studio-android-dc3bdc54-efb4-4d33-a027-4e2728005a54";
const OWNER_EMAIL = "priyaranjansingha661@gmail.com";

let testEnv;

function validProductPayload(overrides = {}) {
  return {
    name: "তাজা জ্যোতি আলু",
    category: "আলু",
    unit: "কেজি",
    purchasePrice: 20,
    sellingPrice: 28,
    stock: 30,
    lowStockThreshold: 5,
    description: "নতুন ফসল",
    imagePath: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function validSettingsPayload(overrides = {}) {
  return {
    storeNameBn: "ঘরের বাজার",
    storeNameEn: "Ghorer Bazar",
    storePhone: "9876543210",
    storeAddress: "কলকাতা",
    deliveryCharge: 20,
    freeDeliveryAbove: 299,
    defaultLowStockThreshold: 5,
    upiId: "ghorerbazar@okicici",
    upiPayeeName: "Ghorer Bazar",
    qrCodeImagePath: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
    promoBannerTitle: "আজকে ২০ টাকার ধনেপাতা ফ্রী",
    promoBannerSubtitle: "২৯৯ টাকার অর্ডার করলে",
    promoBannerEnabled: true,
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function validOrderPayload(customerId, overrides = {}) {
  return {
    orderNumber: "GB-10001",
    customerId,
    customerName: "রাহুল দাস",
    customerPhone: "9876543210",
    deliveryAddress: "কলকাতা ৭০০০২৯, পশ্চিমবঙ্গ",
    items: [
      {
        productId: "prod1",
        productName: "তাজা জ্যোতি আলু",
        productUnit: "কেজি",
        productImagePath: "",
        quantity: 2,
        purchasePrice: 20,
        sellingPrice: 28,
      },
    ],
    totalAmount: 56,
    totalCost: 40,
    totalProfit: 16,
    status: "PENDING",
    stockDeducted: true,
    paymentMethod: "COD",
    paymentStatus: "PENDING",
    paymentReference: "",
    paymentVerifiedAt: null,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

describe("Ghorer Bazar Firestore Security Rules", () => {
  before(async () => {
    const rules = fs.readFileSync(path.join(__dirname, "firestore.rules"), "utf8");
    const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host,
        port: Number(portStr),
        rules,
      },
    });
    await testEnv.clearFirestore();
  });

  after(async () => {
    if (testEnv) {
      await testEnv.cleanup();
    }
  });

  test("unauthenticated users are denied across all collections", async () => {
    const unauthDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
    await assertFails(getDocs(collection(unauthDb, "products")));
    await assertFails(getDoc(doc(unauthDb, "settings", "store")));
    await assertFails(getDoc(doc(unauthDb, "users", "cust1")));
    await assertFails(getDocs(collection(unauthDb, "orders")));
    await assertFails(setDoc(doc(unauthDb, "products", "p1"), validProductPayload()));
  });

  test("verified owner admin can manage products and settings, while unverified spoofed owner and customers are denied", async () => {
    const ownerDb = testEnv
      .authenticatedContext("owner-uid", {
        email: OWNER_EMAIL,
        email_verified: true,
      })
      .firestore(DATABASE_ID);

    const spoofedOwnerDb = testEnv
      .authenticatedContext("spoof-uid", {
        email: OWNER_EMAIL,
        email_verified: false,
      })
      .firestore(DATABASE_ID);

    const customerDb = testEnv
      .authenticatedContext("cust1", {
        email: "friend@gmail.com",
        email_verified: true,
      })
      .firestore(DATABASE_ID);

    // Verified owner creates product and store settings
    await assertSucceeds(setDoc(doc(ownerDb, "products", "prod1"), validProductPayload()));
    await assertSucceeds(setDoc(doc(ownerDb, "settings", "store"), validSettingsPayload()));

    // Spoofed unverified email CANNOT create/modify products or settings
    await assertFails(setDoc(doc(spoofedOwnerDb, "products", "prod2"), validProductPayload()));
    await assertFails(setDoc(doc(spoofedOwnerDb, "settings", "store"), validSettingsPayload({ upiId: "evil@upi" })));

    // Customer CANNOT create/modify/delete products or store settings
    await assertFails(setDoc(doc(customerDb, "products", "prod3"), validProductPayload()));
    await assertFails(updateDoc(doc(customerDb, "products", "prod1"), { sellingPrice: 1, updatedAt: serverTimestamp() }));
    await assertFails(deleteDoc(doc(customerDb, "products", "prod1")));
    await assertFails(
      updateDoc(doc(customerDb, "settings", "store"), { promoBannerTitle: "Hacked", updatedAt: serverTimestamp() })
    );

    // Any signed-in customer CAN read products and store settings across devices
    const prodList = await assertSucceeds(getDocs(collection(customerDb, "products")));
    assert.equal(prodList.size, 1);
    const settingsSnap = await assertSucceeds(getDoc(doc(customerDb, "settings", "store")));
    assert.equal(settingsSnap.data().promoBannerTitle, "আজকে ২০ টাকার ধনেপাতা ফ্রী");
  });

  test("customers can only decrement stock during checkout and cannot inflate stock or alter prices", async () => {
    const customerDb = testEnv
      .authenticatedContext("cust1", {
        email: "friend@gmail.com",
        email_verified: true,
      })
      .firestore(DATABASE_ID);

    // Stock decrement (30 -> 28) is allowed
    await assertSucceeds(
      updateDoc(doc(customerDb, "products", "prod1"), {
        stock: 28,
        updatedAt: serverTimestamp(),
      })
    );

    // Stock inflation (28 -> 99) is DENIED
    await assertFails(
      updateDoc(doc(customerDb, "products", "prod1"), {
        stock: 99,
        updatedAt: serverTimestamp(),
      })
    );

    // Changing sellingPrice alongside stock is DENIED
    await assertFails(
      updateDoc(doc(customerDb, "products", "prod1"), {
        stock: 27,
        sellingPrice: 1,
        updatedAt: serverTimestamp(),
      })
    );
  });

  test("user profiles and private carts are strictly isolated per user and listable only by owner admin", async () => {
    const cust1Db = testEnv
      .authenticatedContext("cust1", { email: "cust1@gmail.com", email_verified: true })
      .firestore(DATABASE_ID);
    const cust2Db = testEnv
      .authenticatedContext("cust2", { email: "cust2@gmail.com", email_verified: true })
      .firestore(DATABASE_ID);
    const ownerDb = testEnv
      .authenticatedContext("owner-uid", { email: OWNER_EMAIL, email_verified: true })
      .firestore(DATABASE_ID);

    await assertSucceeds(
      setDoc(doc(cust1Db, "users", "cust1"), {
        userId: "cust1",
        name: "ক্রেতা ১",
        phone: "9876543210",
        email: "cust1@gmail.com",
        address: "কলকাতা",
        authMethod: "GOOGLE",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );

    await assertSucceeds(
      setDoc(doc(cust1Db, "users", "cust1", "cart", "prod1"), {
        productId: "prod1",
        quantity: 2,
        addedAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );

    // Cross-user PII & cart access is strictly DENIED
    await assertFails(getDoc(doc(cust2Db, "users", "cust1")));
    await assertFails(getDocs(collection(cust2Db, "users")));
    await assertFails(getDocs(collection(cust2Db, "users", "cust1", "cart")));
    await assertFails(
      setDoc(doc(cust2Db, "users", "cust1", "cart", "prod1"), {
        productId: "prod1",
        quantity: 1,
        addedAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );

    // Admin can list customer directory
    const usersList = await assertSucceeds(getDocs(collection(ownerDb, "users")));
    assert.equal(usersList.size, 1);
  });

  test("orders enforce ownership, valid initial payment states, scoped queries, and admin-only payment verification", async () => {
    const cust1Db = testEnv
      .authenticatedContext("cust1", { email: "cust1@gmail.com", email_verified: true })
      .firestore(DATABASE_ID);
    const cust2Db = testEnv
      .authenticatedContext("cust2", { email: "cust2@gmail.com", email_verified: true })
      .firestore(DATABASE_ID);
    const ownerDb = testEnv
      .authenticatedContext("owner-uid", { email: OWNER_EMAIL, email_verified: true })
      .firestore(DATABASE_ID);

    // Customer cannot spoof PAID or ACCEPTED on create
    await assertFails(
      setDoc(
        doc(cust1Db, "orders", "badOrder1"),
        validOrderPayload("cust1", { paymentStatus: "PAID" })
      )
    );
    await assertFails(
      setDoc(
        doc(cust1Db, "orders", "badOrder2"),
        validOrderPayload("cust1", { status: "ACCEPTED" })
      )
    );
    // QR order without 6-char UTR is denied
    await assertFails(
      setDoc(
        doc(cust1Db, "orders", "badQr"),
        validOrderPayload("cust1", {
          paymentMethod: "QR_CODE",
          paymentStatus: "PENDING_VERIFICATION",
          paymentReference: "123",
        })
      )
    );

    // Valid COD order & QR order succeed
    await assertSucceeds(setDoc(doc(cust1Db, "orders", "order1"), validOrderPayload("cust1")));
    await assertSucceeds(
      setDoc(
        doc(cust1Db, "orders", "order2"),
        validOrderPayload("cust1", {
          orderNumber: "GB-10002",
          paymentMethod: "QR_CODE",
          paymentStatus: "PENDING_VERIFICATION",
          paymentReference: "UTR408912345",
        })
      )
    );

    // Unscoped orders list denied for customer, scoped customerId query succeeds
    await assertFails(getDocs(collection(cust1Db, "orders")));
    const myOrders = await assertSucceeds(
      getDocs(query(collection(cust1Db, "orders"), where("customerId", "==", "cust1")))
    );
    assert.equal(myOrders.size, 2);

    // Cross-customer order read or query denied
    await assertFails(getDoc(doc(cust2Db, "orders", "order1")));
    await assertFails(
      getDocs(query(collection(cust2Db, "orders"), where("customerId", "==", "cust1")))
    );

    // Customer cannot mark own order PAID, but CAN cancel PENDING order
    await assertFails(
      updateDoc(doc(cust1Db, "orders", "order1"), {
        paymentStatus: "PAID",
        updatedAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      updateDoc(doc(cust1Db, "orders", "order1"), {
        status: "CANCELLED",
        updatedAt: serverTimestamp(),
      })
    );

    // Admin CAN list all orders, verify QR payment as PAID, and delete is blocked for everyone
    const allOrders = await assertSucceeds(getDocs(collection(ownerDb, "orders")));
    assert.equal(allOrders.size, 2);
    await assertSucceeds(
      updateDoc(doc(ownerDb, "orders", "order2"), {
        status: "ACCEPTED",
        paymentStatus: "PAID",
        paymentVerifiedAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      })
    );
    await assertFails(deleteDoc(doc(ownerDb, "orders", "order2")));
  });

  test("global catch-all denies undocumented collections", async () => {
    const ownerDb = testEnv
      .authenticatedContext("owner-uid", { email: OWNER_EMAIL, email_verified: true })
      .firestore(DATABASE_ID);
    await assertFails(setDoc(doc(ownerDb, "secret_admin", "doc1"), { a: 1 }));
    await assertFails(getDoc(doc(ownerDb, "secret_admin", "doc1")));
  });
});
