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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);
const futureDate = () => new Date(Date.now() + 60000);

function validUserMeta(uid, ts = pastDate(10000)) {
  return {
    userId: uid,
    nombreTaller: "SuiteAtelier",
    simboloMoneda: "$",
    materialesCount: 3,
    productosCount: 2,
    pedidosCount: 1,
    email: "alice@example.com",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMaterial(localId = 1, ts = pastDate(10000)) {
  return {
    localId,
    nombre: "Tela satinada",
    unidad: "m",
    costoUnitario: 4.5,
    cantidadDisponible: 10,
    imagenPath: "",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validProducto(localId = 1, ts = pastDate(10000)) {
  return {
    localId,
    nombre: "Corbatín Clásico",
    genero: "Caballero",
    precioVenta: 12.0,
    imagenPath: "",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validReceta(localId = 1, ts = pastDate(10000)) {
  return {
    localId,
    productoId: 1,
    materialId: 1,
    cantidadUsada: 0.25,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPedido(localId = 1, ts = pastDate(10000), includeConcretado = false) {
  const doc = {
    localId,
    numeroPedido: 101,
    clienteNombre: "María Pérez",
    clienteTelefono: "+573001112233",
    notas: "Empacar para regalo",
    pedidoListo: includeConcretado,
    pagoRecibido: includeConcretado,
    montoAbonado: includeConcretado ? 24 : 10,
    concretado: includeConcretado,
    totalVenta: 24,
    totalCostoMateriales: 8.5,
    gananciaNeta: 15.5,
    fechaCreacionMillis: Date.now() - 3600000,
    createdAt: ts,
    updatedAt: ts,
  };
  if (includeConcretado) {
    doc.fechaConcretadoMillis = Date.now() - 1000;
  }
  return doc;
}

function validPedidoItem(localId = 1, ts = pastDate(10000)) {
  return {
    localId,
    pedidoId: 1,
    productoId: 1,
    nombreProducto: "Corbatín Clásico",
    cantidad: 2,
    precioUnitario: 12,
    costoMaterialUnitario: 4.25,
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

test("Unauthenticated users cannot read, list, or write any backup path", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").get());
  await assertFails(unauth.doc(`users/${ALICE_UID}`).get());
  await assertFails(unauth.doc(`users/${ALICE_UID}`).set(validUserMeta(ALICE_UID)));
  await assertFails(unauth.collection(`users/${ALICE_UID}/materiales`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/materiales/mat_1`).set(validMaterial(1))
  );
  await assertFails(unauth.doc("other_collection/doc_1").get());
});

test("Users cannot list /users root collection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").get());
});

test("Owner can create, update, get, and delete own user backup metadata", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = alice.doc(`users/${ALICE_UID}`);
  const created = pastDate(10000);

  await assertSucceeds(ref.set(validUserMeta(ALICE_UID, created)));
  await assertSucceeds(ref.get());

  // Partial update preserving userId & createdAt
  await assertSucceeds(
    ref.update({
      nombreTaller: "SuiteAtelier Studio",
      materialesCount: 4,
      updatedAt: pastDate(1000),
    })
  );

  // Reject mutating userId or createdAt
  await assertFails(ref.update({ userId: BOB_UID, updatedAt: pastDate(500) }));
  await assertFails(ref.update({ createdAt: pastDate(500), updatedAt: pastDate(500) }));

  // Reject extra ghost field on update
  await assertFails(ref.update({ role: "admin", updatedAt: pastDate(500) }));

  // Reject future updatedAt
  await assertFails(ref.update({ materialesCount: 5, updatedAt: futureDate() }));

  await assertSucceeds(ref.delete());
});

test("User backup metadata allows omitting optional email and rejects spoofing/extra id", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const metaNoEmail = validUserMeta(ALICE_UID);
  delete metaNoEmail.email;
  await assertSucceeds(alice.doc(`users/${ALICE_UID}`).set(metaNoEmail));

  await testEnv.clearFirestore();

  // Spoofed userId inside body
  await assertFails(alice.doc(`users/${ALICE_UID}`).set(validUserMeta(BOB_UID)));

  // Extra @DocumentId 'id' key forbidden
  await assertFails(
    alice.doc(`users/${ALICE_UID}`).set({
      id: ALICE_UID,
      ...validUserMeta(ALICE_UID),
    })
  );

  // Oversized nombreTaller
  await assertFails(
    alice.doc(`users/${ALICE_UID}`).set({
      ...validUserMeta(ALICE_UID),
      nombreTaller: "A".repeat(151),
    })
  );
});

test("Owner can create, list, partial update, and delete all 5 backup subcollections", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const updated = pastDate(1000);

  // Materiales
  const matRef = alice.doc(`users/${ALICE_UID}/materiales/mat_1`);
  await assertSucceeds(matRef.set(validMaterial(1, created)));
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/materiales`).get());
  await assertSucceeds(
    matRef.update({ cantidadDisponible: 8.5, updatedAt: updated })
  );
  await assertFails(matRef.update({ localId: 2, updatedAt: updated }));
  await assertFails(matRef.update({ createdAt: updated, updatedAt: updated }));
  await assertFails(matRef.update({ costoUnitario: -1, updatedAt: updated }));
  await assertSucceeds(matRef.delete());

  // Productos
  const prodRef = alice.doc(`users/${ALICE_UID}/productos/prod_1`);
  await assertSucceeds(prodRef.set(validProducto(1, created)));
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/productos`).get());
  await assertSucceeds(prodRef.update({ precioVenta: 14.5, updatedAt: updated }));
  await assertFails(prodRef.update({ nombre: "", updatedAt: updated }));
  await assertSucceeds(prodRef.delete());

  // Recetas
  const recRef = alice.doc(`users/${ALICE_UID}/recetas/rec_1`);
  await assertSucceeds(recRef.set(validReceta(1, created)));
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/recetas`).get());
  await assertSucceeds(recRef.update({ cantidadUsada: 0.5, updatedAt: updated }));
  await assertSucceeds(recRef.delete());

  // Pedidos (without optional fechaConcretadoMillis)
  const pedRef = alice.doc(`users/${ALICE_UID}/pedidos/ped_1`);
  await assertSucceeds(pedRef.set(validPedido(1, created, false)));
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/pedidos`).get());
  await assertSucceeds(
    pedRef.update({
      concretado: true,
      pedidoListo: true,
      pagoRecibido: true,
      fechaConcretadoMillis: Date.now() - 500,
      gananciaNeta: -2.0,
      updatedAt: updated,
    })
  );
  // Reject explicit null for optional fechaConcretadoMillis (Kotlin omits it / uses FieldValue.delete())
  await assertFails(
    pedRef.update({ fechaConcretadoMillis: null, updatedAt: pastDate(200) })
  );
  await assertSucceeds(pedRef.delete());

  // Pedido with fechaConcretadoMillis on create
  const ped2Ref = alice.doc(`users/${ALICE_UID}/pedidos/ped_2`);
  await assertSucceeds(ped2Ref.set(validPedido(2, created, true)));

  // Pedido items
  const itemRef = alice.doc(`users/${ALICE_UID}/pedido_items/item_1`);
  await assertSucceeds(itemRef.set(validPedidoItem(1, created)));
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/pedido_items`).get());
  await assertSucceeds(itemRef.update({ cantidad: 3, updatedAt: updated }));
  await assertFails(itemRef.update({ cantidad: 0, updatedAt: updated }));
  await assertSucceeds(itemRef.delete());
});

test("Rejects invalid doc IDs, extra id keys, future timestamps, and oversized strings in subcollections", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    alice.doc(`users/${ALICE_UID}/materiales/bad id!`).set(validMaterial(1))
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/materiales/mat_2`).set({
      id: "mat_2",
      ...validMaterial(2),
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/materiales/mat_3`).set(validMaterial(3, futureDate()))
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/pedidos/ped_big`).set({
      ...validPedido(10),
      notas: "x".repeat(2001),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's backup", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}`).set(validUserMeta(ALICE_UID));
    await db.doc(`users/${ALICE_UID}/materiales/mat_1`).set(validMaterial(1));
    await db.doc(`users/${ALICE_UID}/pedidos/ped_1`).set(validPedido(1));
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.doc(`users/${ALICE_UID}`).get());
  await assertFails(bob.doc(`users/${ALICE_UID}`).update({ nombreTaller: "Hacked" }));
  await assertFails(bob.doc(`users/${ALICE_UID}`).delete());
  await assertFails(bob.collection(`users/${ALICE_UID}/materiales`).get());
  await assertFails(bob.doc(`users/${ALICE_UID}/materiales/mat_1`).get());
  await assertFails(
    bob.doc(`users/${ALICE_UID}/materiales/mat_9`).set(validMaterial(9))
  );
  await assertFails(
    bob.doc(`users/${ALICE_UID}/pedidos/ped_1`).update({ notas: "Hacked" })
  );
  await assertFails(bob.doc(`users/${ALICE_UID}/pedidos/ped_1`).delete());
});

// --- PUBLIC WEB STOREFRONT & INCOMING WEB ORDERS TESTS ---

function validTienda(ownerId, activa = true, ts = pastDate(10000)) {
  return {
    ownerId,
    nombreTaller: "SuiteAtelier",
    simboloMoneda: "$",
    activa,
    productosCount: 1,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCatalogItem(localId = 1, disponible = true, ts = pastDate(10000)) {
  return {
    localId,
    nombre: "Corbatín Clásico",
    genero: "Caballero",
    precioVenta: 12.0,
    disponible,
    imagenDataUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validWebOrder(storeId, clienteUid, ts = pastDate(5000)) {
  return {
    storeId,
    clienteUid,
    clienteNombre: "Carlos Ruiz",
    clienteTelefono: "+573009998877",
    metodoEntrega: "delivery",
    notas: "Color vino tinto",
    items: [
      {
        productoId: 1,
        nombreProducto: "Corbatín Clásico (Caballero)",
        cantidad: 2,
        precioUnitario: 12.0,
      },
    ],
    totalEstimado: 24.0,
    estado: "pendiente",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Storefront header & catalog: owner manages; public reads only active store and available items", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Nobody can list all stores
  await assertFails(unauth.collection("tiendas").get());
  await assertFails(bob.collection("tiendas").get());
  await assertFails(alice.collection("tiendas").get());

  // Owner creates active store and rejects ghost fields
  await assertFails(
    alice.doc(`tiendas/${ALICE_UID}`).set({ ...validTienda(ALICE_UID), email: "leak@example.com" })
  );
  await assertSucceeds(alice.doc(`tiendas/${ALICE_UID}`).set(validTienda(ALICE_UID, true, created)));

  // Owner adds 1 available and 1 hidden product; cannot leak recipe/cost keys or unsafe image URLs
  await assertFails(
    alice.doc(`tiendas/${ALICE_UID}/catalogo/prod_bad`).set({
      ...validCatalogItem(9),
      costoMaterial: 3.5,
    })
  );
  await assertFails(
    alice.doc(`tiendas/${ALICE_UID}/catalogo/prod_bad_img`).set({
      ...validCatalogItem(10),
      imagenDataUrl: "data:image/svg+xml;base64,PHN2Zz4=",
    })
  );
  await assertSucceeds(
    alice.doc(`tiendas/${ALICE_UID}/catalogo/prod_1`).set(validCatalogItem(1, true, created))
  );
  await assertSucceeds(
    alice.doc(`tiendas/${ALICE_UID}/catalogo/prod_2`).set(validCatalogItem(2, false, created))
  );

  // Public can read active store header and query disponible == true
  await assertSucceeds(unauth.doc(`tiendas/${ALICE_UID}`).get());
  await assertSucceeds(
    unauth.collection(`tiendas/${ALICE_UID}/catalogo`).where("disponible", "==", true).get()
  );

  // Public CANNOT run unfiltered catalog list or read hidden item
  await assertFails(unauth.collection(`tiendas/${ALICE_UID}/catalogo`).get());
  await assertFails(unauth.doc(`tiendas/${ALICE_UID}/catalogo/prod_2`).get());

  // Owner CAN run unfiltered catalog list
  await assertSucceeds(alice.collection(`tiendas/${ALICE_UID}/catalogo`).get());

  // Non-owner cannot modify store or catalog
  await assertFails(bob.doc(`tiendas/${ALICE_UID}`).update({ nombreTaller: "Fake", updatedAt: pastDate(1000) }));
  await assertFails(bob.doc(`tiendas/${ALICE_UID}/catalogo/prod_1`).update({ precioVenta: 0.01, updatedAt: pastDate(1000) }));

  // Pausing store blocks public header read while allowing owner read
  await assertSucceeds(
    alice.doc(`tiendas/${ALICE_UID}`).update({ activa: false, updatedAt: pastDate(1000) })
  );
  await assertFails(unauth.doc(`tiendas/${ALICE_UID}`).get());
  await assertSucceeds(alice.doc(`tiendas/${ALICE_UID}`).get());
});

test("Incoming web orders: public guest or signed-in customer creates only on active store; PII isolated to owner", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();

  // Order fails when store does not exist
  await assertFails(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_1`).set(validWebOrder(ALICE_UID, "public_web"))
  );
  await assertFails(
    bob.doc(`tiendas/${ALICE_UID}/pedidos_web/web_1`).set(validWebOrder(ALICE_UID, BOB_UID))
  );

  // Seed active store
  await alice.doc(`tiendas/${ALICE_UID}`).set(validTienda(ALICE_UID, true));

  // Unauthenticated guest CANNOT spoof clienteUid, skip 'pendiente', or submit empty items
  await assertFails(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_spoof_anon`).set(validWebOrder(ALICE_UID, "anon"))
  );
  await assertFails(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_spoof_uid`).set(validWebOrder(ALICE_UID, ALICE_UID))
  );
  await assertFails(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_unauth_state`).set({
      ...validWebOrder(ALICE_UID, "public_web"),
      estado: "importado",
    })
  );
  await assertFails(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_unauth_empty`).set({
      ...validWebOrder(ALICE_UID, "public_web"),
      items: [],
    })
  );

  await assertFails(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_bad_delivery`).set({
      ...validWebOrder(ALICE_UID, "public_web"),
      metodoEntrega: "dron",
    })
  );

  // Valid unauthenticated guest order succeeds with clienteUid == 'public_web'
  const orderRefGuest = unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_guest_1`);
  await assertSucceeds(orderRefGuest.set(validWebOrder(ALICE_UID, "public_web")));
  await assertSucceeds(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_guest_retiro`).set({
      ...validWebOrder(ALICE_UID, "public_web"),
      metodoEntrega: "retiro",
    })
  );

  // Unauthenticated guest CANNOT read, list, update, or delete orders (PII protection)
  await assertFails(orderRefGuest.get());
  await assertFails(unauth.collection(`tiendas/${ALICE_UID}/pedidos_web`).get());
  await assertFails(orderRefGuest.update({ estado: "importado", updatedAt: pastDate(500) }));
  await assertFails(orderRefGuest.delete());

  // Authenticated customer cannot spoof another clienteUid or skip 'pendiente' estado
  await assertFails(
    bob.doc(`tiendas/${ALICE_UID}/pedidos_web/web_spoof`).set(validWebOrder(ALICE_UID, ALICE_UID))
  );
  await assertFails(
    bob.doc(`tiendas/${ALICE_UID}/pedidos_web/web_state`).set({
      ...validWebOrder(ALICE_UID, BOB_UID),
      estado: "importado",
    })
  );

  // Valid signed-in customer order succeeds
  const orderRefBob = bob.doc(`tiendas/${ALICE_UID}/pedidos_web/web_ok_1`);
  await assertSucceeds(orderRefBob.set(validWebOrder(ALICE_UID, BOB_UID)));

  // Non-owner CANNOT read, list, update, or delete orders (PII protection)
  await assertFails(orderRefBob.get());
  await assertFails(bob.collection(`tiendas/${ALICE_UID}/pedidos_web`).get());
  await assertFails(orderRefBob.update({ estado: "importado", updatedAt: pastDate(500) }));
  await assertFails(orderRefBob.delete());

  // Owner can list, read, and transition 'pendiente' -> 'importado'
  const orderRefAlice = alice.doc(`tiendas/${ALICE_UID}/pedidos_web/web_guest_1`);
  await assertSucceeds(alice.collection(`tiendas/${ALICE_UID}/pedidos_web`).get());
  await assertSucceeds(orderRefAlice.get());
  await assertFails(
    orderRefAlice.update({ clienteNombre: "Tampered", updatedAt: pastDate(500) })
  );
  await assertSucceeds(
    orderRefAlice.update({ estado: "importado", updatedAt: pastDate(500) })
  );

  // Terminal state lock: once 'importado', cannot mutate estado again
  await assertFails(
    orderRefAlice.update({ estado: "descartado", updatedAt: pastDate(200) })
  );

  // Inactive store rejects new public or customer orders
  await alice.doc(`tiendas/${ALICE_UID}`).update({ activa: false, updatedAt: pastDate(200) });
  await assertFails(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_closed_guest`).set(validWebOrder(ALICE_UID, "public_web"))
  );
  await assertFails(
    bob.doc(`tiendas/${ALICE_UID}/pedidos_web/web_closed`).set(validWebOrder(ALICE_UID, BOB_UID))
  );
});

test("User backup stores optional metodosCobroJson and storefront exposes active payment accounts & BCV rate", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}`).set({
      ...validUserMeta(ALICE_UID, created),
      metodosCobroJson: JSON.stringify({ tasaEuroBcvApi: 502.52 }),
    })
  );

  const tiendaConCobros = {
    ...validTienda(ALICE_UID, true, created),
    tasaEuroBcv: 502.52,
    tasaEuroBcvActualizada: "2026-12-18 08:30",
    cuentasNacionales: [
      {
        banco: "Banesco",
        titular: "Augusto Peña",
        ciRif: "V26803613",
        numeroCuenta: "01340067970671048091",
      },
    ],
    pagosMoviles: [
      {
        banco: "Banesco",
        titular: "Augusto Peña",
        ciRif: "V26803613",
        telefono: "04124431998",
      },
    ],
    binance: {
      email: "augustepg@gmail.com",
      telefono: "04124431998",
      payId: "1117874293",
    },
  };
  await assertSucceeds(alice.doc(`tiendas/${ALICE_UID}`).set(tiendaConCobros));

  // Malformed national account fails
  await assertFails(
    alice.doc(`tiendas/${ALICE_UID}`).update({
      cuentasNacionales: [{ banco: "Banesco", extraKeyLeak: "nope" }],
      updatedAt: pastDate(500),
    })
  );

  // Web order: pagar_luego without reference succeeds
  await assertSucceeds(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_pay_later`).set({
      ...validWebOrder(ALICE_UID, "public_web"),
      modalidadPago: "pagar_luego",
      metodoPago: "",
      cuentaPagoDestino: "",
      montoPagadoUsd: 0,
      montoPagadoBs: 0,
      tasaEuroBcvUsada: 502.52,
      referenciaPago: "",
    })
  );

  // Web order: pago_completo without reference or valid method fails
  await assertFails(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_pay_full_missing_ref`).set({
      ...validWebOrder(ALICE_UID, "public_web"),
      modalidadPago: "pago_completo",
      metodoPago: "pago_movil",
      cuentaPagoDestino: "Banesco • 04124431998",
      montoPagadoUsd: 24.0,
      montoPagadoBs: 12060.48,
      tasaEuroBcvUsada: 502.52,
      referenciaPago: "",
    })
  );

  // Web order: pago_completo with Pago Movil and reference succeeds
  await assertSucceeds(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_pay_full_ok`).set({
      ...validWebOrder(ALICE_UID, "public_web"),
      modalidadPago: "pago_completo",
      metodoPago: "pago_movil",
      cuentaPagoDestino: "Banesco • 04124431998",
      montoPagadoUsd: 24.0,
      montoPagadoBs: 12060.48,
      tasaEuroBcvUsada: 502.52,
      referenciaPago: "98765432",
    })
  );

  // Web order: abono with Binance succeeds
  await assertSucceeds(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_pay_abono_ok`).set({
      ...validWebOrder(ALICE_UID, "public_web"),
      modalidadPago: "abono",
      metodoPago: "binance",
      cuentaPagoDestino: "Pay ID 1117874293",
      montoPagadoUsd: 12.0,
      montoPagadoBs: 0,
      tasaEuroBcvUsada: 502.52,
      referenciaPago: "BIN-445566",
    })
  );
});

test("Workshop origin ubicacionTaller, Delivery route fields, and Envío nacional (MRW/Tealca/Zoom) validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(10000);

  // User backup stores optional ubicacionTallerJson
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}`).set({
      ...validUserMeta(ALICE_UID, created),
      ubicacionTallerJson: JSON.stringify({ lat: 10.4806, lng: -66.9036, direccion: "Caracas" }),
    })
  );

  // Public store accepts valid ubicacionTaller and rejects invalid coords (0,0) or >90 lat
  await assertFails(
    alice.doc(`tiendas/${ALICE_UID}`).set({
      ...validTienda(ALICE_UID, true, created),
      ubicacionTaller: { lat: 0, lng: 0, direccion: "Invalida" },
    })
  );
  await assertFails(
    alice.doc(`tiendas/${ALICE_UID}`).set({
      ...validTienda(ALICE_UID, true, created),
      ubicacionTaller: { lat: 95, lng: -66.9, direccion: "Fuera de rango" },
    })
  );
  await assertSucceeds(
    alice.doc(`tiendas/${ALICE_UID}`).set({
      ...validTienda(ALICE_UID, true, created),
      ubicacionTaller: { lat: 10.4806, lng: -66.9036, direccion: "Av. Principal, Caracas" },
    })
  );

  // Delivery web order with route price, km, address, lat, lng succeeds
  await assertSucceeds(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_delivery_coords_ok`).set({
      ...validWebOrder(ALICE_UID, "public_web"),
      metodoEntrega: "delivery",
      deliveryCostoUsd: 4.25,
      deliveryDistanciaKm: 8.5,
      deliveryDireccion: "Altamira, Chacao, Caracas",
      deliveryLat: 10.4961,
      deliveryLng: -66.8515,
      totalEstimado: 28.25,
    })
  );

  // Envío nacional: missing required fields fails
  await assertFails(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_envio_incomplete`).set({
      ...validWebOrder(ALICE_UID, "public_web"),
      metodoEntrega: "envio_nacional",
      envioEmpresa: "mrw",
      envioNombre: "Ana",
      envioApellido: "",
      envioCedula: "V20111222",
      envioTelefono: "+58 412 0000000",
      envioOficina: "MRW Chacao",
    })
  );

  // Envío nacional: unsupported courier fails
  await assertFails(
    unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_envio_bad_courier`).set({
      ...validWebOrder(ALICE_UID, "public_web"),
      metodoEntrega: "envio_nacional",
      envioEmpresa: "dhl",
      envioNombre: "Ana",
      envioApellido: "López",
      envioCedula: "V20111222",
      envioTelefono: "+58 412 0000000",
      envioOficina: "Oficina Principal",
    })
  );

  // Envío nacional: MRW, Tealca, Zoom with all 5 fields succeed
  for (const courier of ["mrw", "tealca", "zoom"]) {
    await assertSucceeds(
      unauth.doc(`tiendas/${ALICE_UID}/pedidos_web/web_envio_${courier}_ok`).set({
        ...validWebOrder(ALICE_UID, "public_web"),
        metodoEntrega: "envio_nacional",
        envioEmpresa: courier,
        envioNombre: "Ana",
        envioApellido: "López",
        envioCedula: "V20111222",
        envioTelefono: "+58 412 0000000",
        envioOficina: `Agencia ${courier.toUpperCase()} Centro`,
      })
    );
  }
});

test("Cloud backup supports optional imagenesCount and validated imagenDataUrl for materials and products", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(5000);
  const updated = pastDate(1000);

  // User metadata with imagenesCount
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}`).set({
      ...validUserMeta(ALICE_UID, ts),
      imagenesCount: 2,
    })
  );
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}`).update({
      imagenesCount: 5,
      updatedAt: updated,
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}`).update({
      imagenesCount: -1,
      updatedAt: pastDate(500),
    })
  );

  // Material with valid JPEG data URL (realistic ~200k base64 length)
  const validLargeJpeg = `data:image/jpeg;base64,${"A".repeat(200000)}`;
  const validWebp = "data:image/webp;base64,UklGRh4AAABXRUJQVlA4TBEAAAAvAAAAAAfQ//73v/+BiOh/AAA=";
  const matRef = alice.doc(`users/${ALICE_UID}/materiales/mat_img_1`);
  await assertSucceeds(
    matRef.set({
      ...validMaterial(10, ts),
      imagenDataUrl: validLargeJpeg,
    })
  );
  await assertSucceeds(
    matRef.update({
      imagenDataUrl: "",
      updatedAt: updated,
    })
  );
  await assertFails(
    matRef.update({
      imagenDataUrl: "data:image/svg+xml;base64,PHN2Zz4=",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    matRef.update({
      imagenDataUrl: `data:image/jpeg;base64,${"A".repeat(280100)}`,
      updatedAt: pastDate(500),
    })
  );

  // Product with valid WebP data URL and invalid non-base64 rejection
  const prodRef = alice.doc(`users/${ALICE_UID}/productos/prod_img_1`);
  await assertSucceeds(
    prodRef.set({
      ...validProducto(10, ts),
      imagenDataUrl: validWebp,
    })
  );
  await assertFails(
    prodRef.update({
      imagenDataUrl: "https://example.com/image.png",
      updatedAt: pastDate(500),
    })
  );

  // Cross-user cannot read or write backed-up images
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.doc(`users/${ALICE_UID}/productos/prod_img_1`).get());
  await assertFails(bob.doc(`users/${ALICE_UID}/materiales/mat_img_1`).get());
});



