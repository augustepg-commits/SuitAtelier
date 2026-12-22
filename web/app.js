import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.0/firebase-app.js";
import {
  collection,
  doc,
  getDoc,
  getDocs,
  getFirestore,
  query,
  serverTimestamp,
  setDoc,
  where
} from "https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js";

const DATABASE_ID = "ai-studio-android-suitatel-4dc78ee3-12fc-4914-9180-b8bb6cbeac56";
const ID_REGEX = /^[a-zA-Z0-9_-]{1,128}$/;

const state = {
  storeId: "",
  storeName: "Giulia Modistería",
  currency: "€",
  workshopPhone: "",
  products: [],
  cartItems: [], // [{ key, localId, qty, colorId, genero, pliegue }]
  activeEditKey: new Map(), // localId -> line.key currently edited on product card
  search: "",
  checkoutStep: 1,
  maxReachedStep: 1,
  deliveryMethod: "retiro",
  paymentMode: "pagar_luego",
  paymentMethod: "",
  selectedAccountIndex: 0,
  abonoUsdInput: "",
  bcvEuroRate: 0,
  bcvEuroUpdated: "",
  bcvEuroSource: "",
  bcvDolarRate: 0,
  binanceRate: 0,
  binanceUpdated: "",
  comprobanteDataUrl: "",
  comprobanteSizeKb: 0,
  workshopLocation: null,
  deliveryCostoUsd: 0,
  deliveryDistanciaKm: 0,
  deliveryDireccion: "",
  deliveryRef: "",
  deliveryLat: null,
  deliveryLng: null,
  deliveryEtaText: "",
  deliveryQuoteReady: false,
  deliveryLoading: false,
  lastPaymentModeTotalAtDeliveryAlert: 0,
  envioEmpresa: "",
  paymentMethods: {
    cuentasNacionales: [],
    pagosMoviles: [],
    binance: null
  },
  catalogOptions: {
    corbatines: [],
    tirantes: [],
    corbatas: [],
    generos: ["Caballero", "Dama", "Niño", "Niña"],
    pliegues: ["1 pliegue", "2 pliegues"],
    precios: {},
    productos: {}
  },
  lastSuccessSummaryText: "",
  orderSubmitted: false,
  submitting: false,
};

const CATALOG_COLORS = [
  // Satinado
  { id: "sat_negro", nombre: "Negro", acabado: "Satinado", hex: "#000000" },
  { id: "sat_blanco", nombre: "Blanco", acabado: "Satinado", hex: "#FFFFFF" },
  { id: "sat_rojo", nombre: "Rojo", acabado: "Satinado", hex: "#CC0009" },
  { id: "sat_rojo_carmin", nombre: "Rojo carmín", acabado: "Satinado", hex: "#AD0313" },
  { id: "sat_azul_marino", nombre: "Azul marino", acabado: "Satinado", hex: "#262A5B" },
  { id: "sat_beige_dorado", nombre: "Beige dorado", acabado: "Satinado", hex: "#CBA57D" },
  { id: "sat_azul_rey", nombre: "Azul rey", acabado: "Satinado", hex: "#0E3CE0" },
  { id: "sat_terracota", nombre: "Terracota", acabado: "Satinado", hex: "#BC5818" },
  { id: "sat_fucsia", nombre: "Fucsia", acabado: "Satinado", hex: "#F735A8" },
  { id: "sat_gris_plata", nombre: "Gris plata", acabado: "Satinado", hex: "#B3B0AC" },
  { id: "sat_naranja", nombre: "Naranja", acabado: "Satinado", hex: "#FF6600" },
  { id: "sat_verde_esmeralda", nombre: "Verde esmeralda", acabado: "Satinado", hex: "#2D6628" },
  { id: "sat_vinotinto", nombre: "Vinotinto", acabado: "Satinado", hex: "#8C072D" },
  // Mate
  { id: "mate_negro", nombre: "Negro mate", acabado: "Mate", hex: "#0A0A0A" },
  { id: "mate_beige", nombre: "Beige mate", acabado: "Mate", hex: "#C9A47E" },
  { id: "mate_rojo_frambuesa", nombre: "Rojo frambuesa", acabado: "Mate", hex: "#C80F2E" },
  { id: "mate_vinotinto", nombre: "Vinotinto mate", acabado: "Mate", hex: "#852341" },
  { id: "mate_verde_bosque", nombre: "Verde bosque", acabado: "Mate", hex: "#35563B" },
  { id: "mate_azul_marino", nombre: "Azul marino mate", acabado: "Mate", hex: "#252D5E" },
  // Brillante
  { id: "bri_verde_salvia", nombre: "Verde salvia", acabado: "Brillante", hex: "#5D7B70" },
  { id: "bri_lila", nombre: "Lila", acabado: "Brillante", hex: "#AE8CB4" },
  { id: "bri_rosa_malva", nombre: "Rosa malva", acabado: "Brillante", hex: "#C27694" },
  { id: "bri_azul_petroleo", nombre: "Azul petróleo", acabado: "Brillante", hex: "#2F6379" },
  { id: "bri_vino", nombre: "Vino brillante", acabado: "Brillante", hex: "#951B3B" },
  { id: "bri_marron_chocolate", nombre: "Marrón chocolate", acabado: "Brillante", hex: "#4F382F" },
  { id: "bri_verde_lima", nombre: "Verde lima", acabado: "Brillante", hex: "#2FA800" },
  { id: "bri_azul_cobalto", nombre: "Azul cobalto", acabado: "Brillante", hex: "#2940B5" },
  { id: "bri_azul_ceruleo", nombre: "Azul cerúleo", acabado: "Brillante", hex: "#007FC2" }
];
const ALL_COLOR_IDS = CATALOG_COLORS.map((c) => c.id);
const DEFAULT_TIRANTES_IDS = [
  "sat_negro", "sat_blanco", "sat_rojo", "sat_azul_marino", "mate_beige",
  "sat_azul_rey", "sat_fucsia", "sat_naranja", "sat_gris_plata", "sat_terracota",
  "mate_verde_bosque", "mate_vinotinto", "bri_verde_salvia", "bri_lila",
  "bri_rosa_malva", "bri_azul_petroleo", "bri_vino", "bri_marron_chocolate",
  "bri_verde_lima", "bri_azul_cobalto", "bri_azul_ceruleo"
];
const ALL_GENDERS = ["Caballero", "Dama", "Niño", "Niña"];
const ALL_PLEATS = ["1 pliegue", "2 pliegues"];

state.catalogOptions = {
  corbatines: [...ALL_COLOR_IDS],
  tirantes: [...DEFAULT_TIRANTES_IDS],
  corbatas: [...ALL_COLOR_IDS],
  generos: [...ALL_GENDERS],
  pliegues: [...ALL_PLEATS],
  precios: {},
  productos: {},
  coloresPersonalizados: []
};

function getAllCatalogColors() {
  const custom = Array.isArray(state.catalogOptions?.coloresPersonalizados)
    ? state.catalogOptions.coloresPersonalizados
    : [];
  return custom.length > 0 ? [...CATALOG_COLORS, ...custom] : CATALOG_COLORS;
}

function detectProductCategory(nombre) {
  const s = String(nombre || "").trim().toLowerCase();
  if (s.includes("corbatín") || s.includes("corbatin") || s.includes("pajarita") || s.includes("moño") || s.includes("mono")) {
    return "corbatines";
  }
  if (s.includes("corbata")) return "corbatas";
  if (s.includes("tirante")) return "tirantes";
  return null;
}

function isMultiGenderLabel(genero) {
  const s = String(genero || "").trim().toLowerCase();
  return s === "varios" || s === "unisex" || s === "todos";
}

function normalizeGenderKey(genero) {
  const s = String(genero || "").trim().toLowerCase();
  if (s === "caballero") return "caballero";
  if (s === "dama") return "dama";
  if (s === "niño" || s === "nino") return "nino";
  if (s === "niña" || s === "nina") return "nina";
  return s;
}

function parseCatalogOptions(rawJson) {
  const fallback = {
    corbatines: [...ALL_COLOR_IDS],
    tirantes: [...DEFAULT_TIRANTES_IDS],
    corbatas: [...ALL_COLOR_IDS],
    generos: [...ALL_GENDERS],
    pliegues: [...ALL_PLEATS],
    precios: {},
    productos: {},
    coloresPersonalizados: []
  };
  if (!rawJson || typeof rawJson !== "string") return fallback;
  try {
    const obj = JSON.parse(rawJson);
    const seenIds = new Set(ALL_COLOR_IDS);
    const coloresPersonalizados = [];
    if (Array.isArray(obj.coloresPersonalizados)) {
      const finishMap = {
        satinado: "Satinado",
        mate: "Mate",
        brillante: "Brillante"
      };
      for (const item of obj.coloresPersonalizados) {
        if (coloresPersonalizados.length >= 100) break;
        if (!item || typeof item !== "object") continue;
        const id = String(item.id || "").trim();
        if (!/^[a-z0-9_]{3,64}$/.test(id) || seenIds.has(id)) continue;
        const nombre = String(item.nombre || "").trim().replace(/\s+/g, " ").slice(0, 40);
        if (!nombre) continue;
        const hexClean = String(item.hex || "").trim().replace(/^#/, "");
        if (!/^[0-9a-fA-F]{6}$/.test(hexClean)) continue;
        const acabadoKey = String(item.acabado || "").trim().toLowerCase();
        const acabado = finishMap[acabadoKey] || "Satinado";
        seenIds.add(id);
        coloresPersonalizados.push({
          id,
          nombre,
          acabado,
          hex: `#${hexClean.toUpperCase()}`,
          esPersonalizado: true
        });
      }
    }
    const validColorIds = Array.from(seenIds);
    const pick = (arr, allowed, fb) =>
      Array.isArray(arr) ? arr.map((x) => String(x || "").trim()).filter((x) => allowed.includes(x)) : fb;
    const precios = {};
    if (obj.precios && typeof obj.precios === "object") {
      for (const [k, v] of Object.entries(obj.precios)) {
        const num = Number(v);
        if (k && Number.isFinite(num) && num > 0) {
          precios[String(k).trim()] = num;
        }
      }
    }
    const productos = {};
    if (obj.productos && typeof obj.productos === "object") {
      for (const [idKey, item] of Object.entries(obj.productos)) {
        const cleanId = String(idKey || "").trim();
        if (!/^\d+$/.test(cleanId) || !item || typeof item !== "object") continue;
        const entry = {};
        if (Array.isArray(item.colores)) {
          entry.colores = item.colores
            .map((x) => String(x || "").trim())
            .filter((x) => validColorIds.includes(x));
        }
        if (Array.isArray(item.generos)) {
          entry.generos = item.generos
            .map((x) => String(x || "").trim())
            .filter((x) => ALL_GENDERS.includes(x));
        }
        if (Array.isArray(item.pliegues)) {
          entry.pliegues = item.pliegues
            .map((x) => String(x || "").trim())
            .filter((x) => ALL_PLEATS.includes(x));
        }
        if (item.precios && typeof item.precios === "object") {
          const pMap = {};
          for (const [pk, pv] of Object.entries(item.precios)) {
            const num = Number(pv);
            if (pk && Number.isFinite(num) && num > 0) {
              pMap[String(pk).trim()] = num;
            }
          }
          if (Object.keys(pMap).length > 0) {
            entry.precios = pMap;
          }
        }
        if (
          entry.colores !== undefined ||
          entry.generos !== undefined ||
          entry.pliegues !== undefined ||
          entry.precios
        ) {
          productos[cleanId] = entry;
        }
      }
    }
    return {
      corbatines: pick(obj.corbatines, validColorIds, fallback.corbatines),
      tirantes: pick(obj.tirantes, validColorIds, fallback.tirantes),
      corbatas: pick(obj.corbatas, validColorIds, fallback.corbatas),
      generos: pick(obj.generos, ALL_GENDERS, fallback.generos),
      pliegues: pick(obj.pliegues, ALL_PLEATS, fallback.pliegues),
      precios,
      productos,
      coloresPersonalizados
    };
  } catch (_) {
    return fallback;
  }
}

function getProductOverride(product) {
  if (!product || product.localId === undefined || product.localId === null) return null;
  return (state.catalogOptions.productos || {})[String(product.localId)] || null;
}

function getPriceOverrideFor(cat, genero) {
  if (!cat || !genero) return null;
  const key = `${cat}_${normalizeGenderKey(genero)}`;
  const val = Number((state.catalogOptions.precios || {})[key]);
  return Number.isFinite(val) && val > 0 ? val : null;
}

function getPriceOverrideForProduct(product, genero) {
  if (!product || !genero) return null;
  const ov = getProductOverride(product);
  if (ov && ov.precios) {
    const direct = Number(ov.precios[normalizeGenderKey(genero)]);
    if (Number.isFinite(direct) && direct > 0) return direct;
  }
  const cat = detectProductCategory(product.nombre);
  return getPriceOverrideFor(cat, genero);
}

function buildVariantKey(localId, colorId = "", genero = "", pliegue = "") {
  return `${localId}|${colorId || ""}|${genero || ""}|${pliegue || ""}`;
}

function getProductById(localId) {
  return state.products.find((p) => p.localId === localId) || null;
}

function getProductLines(localId) {
  return state.cartItems.filter((item) => item.localId === localId);
}

function getProductTotalQty(localId) {
  return getProductLines(localId).reduce((sum, item) => sum + item.qty, 0);
}

function getProductActiveLine(localId) {
  const lines = getProductLines(localId);
  if (lines.length === 0) return null;
  const preferredKey = state.activeEditKey.get(localId);
  if (preferredKey) {
    const match = lines.find((l) => l.key === preferredKey);
    if (match) return match;
  }
  state.activeEditKey.set(localId, lines[0].key);
  return lines[0];
}

function getRequiredOptionSpecs(product) {
  const cat = detectProductCategory(product.nombre);
  const ov = getProductOverride(product);
  const hasCustomColors = Boolean(ov && Array.isArray(ov.colores));
  const enabledColors = (cat || hasCustomColors) ? getEnabledColorsForProduct(product) : [];
  const enabledGenders = getEnabledGendersForProduct(product);
  const enabledPleats = cat === "corbatines" ? getEnabledPleatsForProduct(product) : [];
  return {
    cat,
    enabledColors,
    enabledGenders,
    enabledPleats,
    needsColor: enabledColors.length > 0,
    needsGender: enabledGenders.length > 0,
    needsPleat: enabledPleats.length > 0
  };
}

function getMissingOptionsForLine(line, product) {
  if (!line || !product) return [];
  const specs = getRequiredOptionSpecs(product);
  const missing = [];
  if (specs.needsColor && !specs.enabledColors.some((c) => c.id === line.colorId)) {
    missing.push("color");
  }
  if (specs.needsGender && !specs.enabledGenders.includes(line.genero)) {
    missing.push("genero");
  }
  if (specs.needsPleat && !specs.enabledPleats.includes(line.pliegue)) {
    missing.push("pliegue");
  }
  return missing;
}

function joinSpanishOptions(items, conjunction = "o") {
  const clean = (items || []).map((x) => String(x || "").trim().toLowerCase()).filter(Boolean);
  if (clean.length === 0) return "";
  if (clean.length === 1) return clean[0];
  if (clean.length === 2) return `${clean[0]} ${conjunction} ${clean[1]}`;
  return `${clean.slice(0, -1).join(", ")} ${conjunction} ${clean[clean.length - 1]}`;
}

function describeMissingOption(optionKey, product = null) {
  const specs = product ? getRequiredOptionSpecs(product) : null;
  if (optionKey === "color") {
    return "no has elegido el color";
  }
  if (optionKey === "genero") {
    const genders = specs ? specs.enabledGenders : [];
    const listText = joinSpanishOptions(genders, "o");
    return listText
      ? `no has indicado si es para ${listText}`
      : "no has indicado si es para caballero o dama";
  }
  if (optionKey === "pliegue") {
    const pleats = specs ? specs.enabledPleats : [];
    const listText = joinSpanishOptions(pleats, "o");
    return listText
      ? `no has indicado si es de ${listText}`
      : "no has indicado si es de 1 pliegue o 2 pliegues";
  }
  return optionKey;
}

function formatMissingOptionsLabel(missing, product = null) {
  const parts = (missing || []).map((m) => describeMissingOption(m, product));
  if (parts.length === 0) return "";
  const joined = parts.join(" y ");
  return joined.charAt(0).toUpperCase() + joined.slice(1);
}

function renderStep1VariantWarning(missingEntries) {
  if (!el.step1VariantWarning) return;
  if (!Array.isArray(missingEntries) || missingEntries.length === 0) {
    el.step1VariantWarning.textContent = "";
    el.step1VariantWarning.classList.add("hidden");
    return;
  }
  el.step1VariantWarning.textContent = "";
  const heading = document.createElement("strong");
  heading.textContent = "Antes de continuar, completa estos detalles:";
  el.step1VariantWarning.appendChild(heading);

  const list = document.createElement("ul");
  list.className = "warning-detail-list";
  for (const entry of missingEntries.slice(0, 4)) {
    const li = document.createElement("li");
    const nameEl = document.createElement("strong");
    nameEl.textContent = `${entry.product.nombre}: `;
    const reasonEl = document.createElement("span");
    const parts = entry.missing.map((m) => describeMissingOption(m, entry.product));
    reasonEl.textContent = `${parts.join(" y ")}.`;
    li.append(nameEl, reasonEl);
    list.appendChild(li);
  }
  if (missingEntries.length > 4) {
    const li = document.createElement("li");
    li.textContent = `Y ${missingEntries.length - 4} artículo(s) más.`;
    list.appendChild(li);
  }
  el.step1VariantWarning.appendChild(list);
  el.step1VariantWarning.classList.remove("hidden");
}

function getDefaultLineOptions(product) {
  const specs = getRequiredOptionSpecs(product);
  let genero = "";
  if (specs.enabledGenders.length === 1) {
    genero = specs.enabledGenders[0];
  } else if (product.genero && !isMultiGenderLabel(product.genero) && specs.enabledGenders.includes(product.genero)) {
    genero = product.genero;
  }
  const pliegue = specs.enabledPleats.length === 1 ? specs.enabledPleats[0] : "";
  const colorId = specs.enabledColors.length === 1 ? specs.enabledColors[0].id : "";
  return { colorId, genero, pliegue };
}

function getLineUnitPrice(line, product) {
  const baseGenero = isMultiGenderLabel(product.genero) ? "" : (product.genero || "");
  const activeGenero = (line && line.genero) ? line.genero : baseGenero;
  const override = getPriceOverrideForProduct(product, activeGenero);
  return override !== null ? override : Number(product.precioVenta || 0);
}

function getEffectiveUnitPrice(product) {
  const activeLine = getProductActiveLine(product.localId);
  return getLineUnitPrice(activeLine, product);
}

function getEnabledColorsForCategory(cat) {
  if (!cat) return [];
  const activeIds = new Set(state.catalogOptions[cat] || []);
  return getAllCatalogColors().filter((c) => activeIds.has(c.id));
}

function getEnabledColorsForProduct(product) {
  const ov = getProductOverride(product);
  if (ov && Array.isArray(ov.colores)) {
    const activeIds = new Set(ov.colores);
    return getAllCatalogColors().filter((c) => activeIds.has(c.id));
  }
  const cat = detectProductCategory(product.nombre);
  return getEnabledColorsForCategory(cat);
}

function getEnabledGendersForProduct(product) {
  const ov = getProductOverride(product);
  if (ov && Array.isArray(ov.generos)) {
    return ov.generos;
  }
  return state.catalogOptions.generos || [];
}

function getEnabledPleatsForProduct(product) {
  const ov = getProductOverride(product);
  if (ov && Array.isArray(ov.pliegues)) {
    return ov.pliegues;
  }
  return state.catalogOptions.pliegues || [];
}

function getLineColorObj(line, product) {
  if (!line || !line.colorId || !product) return null;
  return getEnabledColorsForProduct(product).find((c) => c.id === line.colorId) || null;
}

function formatLineVariantParts(line, product) {
  if (!line || !product) return [];
  const specs = getRequiredOptionSpecs(product);
  const parts = [];
  if (line.colorId) {
    const colorObj = specs.enabledColors.find((c) => c.id === line.colorId);
    if (colorObj) parts.push(`${colorObj.nombre} (${colorObj.acabado})`);
  }
  if (line.genero && specs.enabledGenders.includes(line.genero)) {
    parts.push(line.genero);
  }
  if (specs.cat === "corbatines" && line.pliegue && specs.enabledPleats.includes(line.pliegue)) {
    parts.push(line.pliegue);
  }
  return parts;
}

function formatItemVariantParts(product) {
  return formatLineVariantParts(getProductActiveLine(product.localId), product);
}

function setVariantFieldOnActiveLine(localId, field, value) {
  const product = getProductById(localId);
  if (!product) return;
  const line = getProductActiveLine(localId);
  if (!line) return;
  const nextVal = line[field] === value ? "" : value;
  const updated = {
    ...line,
    [field]: nextVal
  };
  const newKey = buildVariantKey(localId, updated.colorId, updated.genero, updated.pliegue);
  updated.key = newKey;

  const existingDuplicate = state.cartItems.find((x) => x !== line && x.key === newKey);
  if (existingDuplicate) {
    existingDuplicate.qty = Math.min(500, existingDuplicate.qty + line.qty);
    state.cartItems = state.cartItems.filter((x) => x !== line);
    state.activeEditKey.set(localId, existingDuplicate.key);
  } else {
    const idx = state.cartItems.indexOf(line);
    if (idx >= 0) {
      state.cartItems[idx] = updated;
      state.activeEditKey.set(localId, newKey);
    }
  }
  setFormError("");
  updateProductCardDom(localId);
  renderCart();
  scheduleSaveDraft();
}

const el = {
  storeTitle: document.getElementById("store-title"),
  storeSubtitle: document.getElementById("store-subtitle"),
  loadingView: document.getElementById("loading-view"),
  messageView: document.getElementById("message-view"),
  messageTitle: document.getElementById("message-title"),
  messageBody: document.getElementById("message-body"),
  storeView: document.getElementById("store-view"),
  searchWrap: document.getElementById("search-wrap"),
  searchInput: document.getElementById("search-input"),
  catalogGrid: document.getElementById("catalog-grid"),
  emptyCatalog: document.getElementById("empty-catalog"),
  checkoutCard: document.getElementById("checkout-card"),
  draftSavedBadge: document.getElementById("draft-saved-badge"),
  checkoutStepper: document.getElementById("checkout-stepper"),
  wizardStep1: document.getElementById("wizard-step-1"),
  wizardStep2: document.getElementById("wizard-step-2"),
  wizardStep3: document.getElementById("wizard-step-3"),
  wizardStep4: document.getElementById("wizard-step-4"),
  wizardNext1: document.getElementById("wizard-next-1"),
  wizardNext2: document.getElementById("wizard-next-2"),
  wizardNext3: document.getElementById("wizard-next-3"),
  step1VariantWarning: document.getElementById("step1-variant-warning"),
  step4SummaryPill: document.getElementById("step4-summary-pill"),
  deliveryAddedNotice: document.getElementById("delivery-added-notice"),
  bcvRateBar: document.getElementById("bcv-rate-bar"),
  bcvRateLabel: document.getElementById("bcv-rate-label"),
  bcvRateSub: document.getElementById("bcv-rate-sub"),
  refreshBcvBtn: document.getElementById("refresh-bcv-btn"),
  cartSummary: document.getElementById("cart-summary"),
  orderForm: document.getElementById("order-form"),
  formError: document.getElementById("form-error"),
  clientName: document.getElementById("client-name"),
  clientPhoneCode: document.getElementById("client-phone-code"),
  clientPhone: document.getElementById("client-phone"),
  errClientName: document.getElementById("err-client-name"),
  errClientPhone: document.getElementById("err-client-phone"),
  deliveryGroup: document.getElementById("delivery-group"),
  deliveryPanel: document.getElementById("delivery-panel"),
  deliveryConfigWarning: document.getElementById("delivery-config-warning"),
  deliveryMapsWrap: document.getElementById("delivery-maps-wrap"),
  deliveryAddressInput: document.getElementById("delivery-address-input"),
  deliverySearchBtn: document.getElementById("delivery-search-btn"),
  deliverySearchResults: document.getElementById("delivery-search-results"),
  deliveryGpsBtn: document.getElementById("delivery-gps-btn"),
  deliveryMap: document.getElementById("delivery-map"),
  deliveryLoadingBar: document.getElementById("delivery-loading-bar"),
  deliveryQuoteCard: document.getElementById("delivery-quote-card"),
  deliveryQuotePrice: document.getElementById("delivery-quote-price"),
  deliveryQuoteEta: document.getElementById("delivery-quote-eta"),
  deliveryQuoteAddress: document.getElementById("delivery-quote-address"),
  deliveryRouteError: document.getElementById("delivery-route-error"),
  deliveryManualWrap: document.getElementById("delivery-manual-wrap"),
  deliveryManualAddress: document.getElementById("delivery-manual-address"),
  deliveryRefInput: document.getElementById("delivery-ref-input"),
  errDeliveryManual: document.getElementById("err-delivery-manual"),
  errDelivery: document.getElementById("err-delivery"),
  envioPanel: document.getElementById("envio-panel"),
  envioCopyContactBtn: document.getElementById("envio-copy-contact-btn"),
  courierGroup: document.getElementById("courier-group"),
  errEnvioCourier: document.getElementById("err-envio-courier"),
  envioFieldsWrap: document.getElementById("envio-fields-wrap"),
  envioNombre: document.getElementById("envio-nombre"),
  envioApellido: document.getElementById("envio-apellido"),
  envioCedula: document.getElementById("envio-cedula"),
  envioPhoneCode: document.getElementById("envio-phone-code"),
  envioTelefono: document.getElementById("envio-telefono"),
  envioOficina: document.getElementById("envio-oficina"),
  errEnvioNombre: document.getElementById("err-envio-nombre"),
  errEnvioApellido: document.getElementById("err-envio-apellido"),
  errEnvioCedula: document.getElementById("err-envio-cedula"),
  errEnvioTelefono: document.getElementById("err-envio-telefono"),
  errEnvioOficina: document.getElementById("err-envio-oficina"),
  paymentModeGroup: document.getElementById("payment-mode-group"),
  fabricacionNotice: document.getElementById("fabricacion-notice"),
  abonoPanel: document.getElementById("abono-panel"),
  abonoPreset50: document.getElementById("abono-preset-50"),
  abonoPreset30: document.getElementById("abono-preset-30"),
  abonoUsdInput: document.getElementById("abono-usd-input"),
  errAbonoInput: document.getElementById("err-abono-input"),
  abonoBsHint: document.getElementById("abono-bs-hint"),
  paymentDetailsPanel: document.getElementById("payment-details-panel"),
  binanceSavingsHint: document.getElementById("binance-savings-hint"),
  paymentMethodTabs: document.getElementById("payment-method-tabs"),
  paymentAccountChips: document.getElementById("payment-account-chips"),
  paymentAccountCard: document.getElementById("payment-account-card"),
  paymentNoMethods: document.getElementById("payment-no-methods"),
  payerSectionSub: document.getElementById("payer-section-sub"),
  payerBankWrap: document.getElementById("payer-bank-wrap"),
  payerBankInput: document.getElementById("payer-bank-input"),
  payerPhoneField: document.getElementById("payer-phone-field"),
  payerPhoneInput: document.getElementById("payer-phone-input"),
  payerIdLabel: document.getElementById("payer-id-label"),
  payerIdInput: document.getElementById("payer-id-input"),
  payerBinanceWrap: document.getElementById("payer-binance-wrap"),
  payerBinanceInput: document.getElementById("payer-binance-input"),
  paymentRefLabel: document.getElementById("payment-ref-label"),
  paymentRefInput: document.getElementById("payment-ref-input"),
  errPaymentRef: document.getElementById("err-payment-ref"),
  paymentRefHint: document.getElementById("payment-ref-hint"),
  proofUploadBox: document.getElementById("proof-upload-box"),
  paymentProofInput: document.getElementById("payment-proof-input"),
  paymentProofTrigger: document.getElementById("payment-proof-trigger"),
  proofUploadHelper: document.getElementById("proof-upload-helper"),
  proofPreviewWrap: document.getElementById("proof-preview-wrap"),
  paymentProofPreview: document.getElementById("payment-proof-preview"),
  proofStatusText: document.getElementById("proof-status-text"),
  removeProofBtn: document.getElementById("remove-proof-btn"),
  proofErrorText: document.getElementById("proof-error-text"),
  clientNotes: document.getElementById("client-notes"),
  submitOrderBtn: document.getElementById("submit-order-btn"),
  successView: document.getElementById("success-view"),
  successOrderCode: document.getElementById("success-order-code"),
  successTitle: document.getElementById("success-title"),
  successSubtitle: document.getElementById("success-subtitle"),
  successSummary: document.getElementById("success-summary"),
  successWhatsappBtn: document.getElementById("success-whatsapp-btn"),
  successCopyBtn: document.getElementById("success-copy-btn"),
  newOrderBtn: document.getElementById("new-order-btn"),
  stickyBar: document.getElementById("sticky-bar"),
  stickyTotal: document.getElementById("sticky-total"),
  stickyCount: document.getElementById("sticky-count"),
  goCheckoutBtn: document.getElementById("go-checkout-btn"),
};

let db = null;
let leafletLoadPromise = null;
let deliveryMapInstance = null;
let workshopMarker = null;
let customerMarker = null;
let routePolyline = null;
let searchDebounceTimer = null;

const SUGGESTED_COUNTRIES = [
  { iso: "VE", flag: "🇻🇪", name: "Venezuela", code: "+58" },
  { iso: "CO", flag: "🇨🇴", name: "Colombia", code: "+57" },
  { iso: "US", flag: "🇺🇸", name: "Estados Unidos", code: "+1" },
  { iso: "MX", flag: "🇲🇽", name: "México", code: "+52" },
  { iso: "ES", flag: "🇪🇸", name: "España", code: "+34" },
  { iso: "PE", flag: "🇵🇪", name: "Perú", code: "+51" },
  { iso: "CL", flag: "🇨🇱", name: "Chile", code: "+56" },
  { iso: "EC", flag: "🇪🇨", name: "Ecuador", code: "+593" },
  { iso: "AR", flag: "🇦🇷", name: "Argentina", code: "+54" },
  { iso: "PA", flag: "🇵🇦", name: "Panamá", code: "+507" }
];

const ALL_OTHER_COUNTRIES = [
  { iso: "AF", flag: "🇦🇫", name: "Afganistán", code: "+93" },
  { iso: "AL", flag: "🇦🇱", name: "Albania", code: "+355" },
  { iso: "DE", flag: "🇩🇪", name: "Alemania", code: "+49" },
  { iso: "AD", flag: "🇦🇩", name: "Andorra", code: "+376" },
  { iso: "AO", flag: "🇦🇴", name: "Angola", code: "+244" },
  { iso: "AG", flag: "🇦🇬", name: "Antigua y Barbuda", code: "+1268" },
  { iso: "SA", flag: "🇸🇦", name: "Arabia Saudita", code: "+966" },
  { iso: "DZ", flag: "🇩🇿", name: "Argelia", code: "+213" },
  { iso: "AM", flag: "🇦🇲", name: "Armenia", code: "+374" },
  { iso: "AW", flag: "🇦🇼", name: "Aruba", code: "+297" },
  { iso: "AU", flag: "🇦🇺", name: "Australia", code: "+61" },
  { iso: "AT", flag: "🇦🇹", name: "Austria", code: "+43" },
  { iso: "AZ", flag: "🇦🇿", name: "Azerbaiyán", code: "+994" },
  { iso: "BS", flag: "🇧🇸", name: "Bahamas", code: "+1242" },
  { iso: "BD", flag: "🇧🇩", name: "Bangladés", code: "+880" },
  { iso: "BB", flag: "🇧🇧", name: "Barbados", code: "+1246" },
  { iso: "BH", flag: "🇧🇭", name: "Baréin", code: "+973" },
  { iso: "BE", flag: "🇧🇪", name: "Bélgica", code: "+32" },
  { iso: "BZ", flag: "🇧🇿", name: "Belice", code: "+501" },
  { iso: "BJ", flag: "🇧🇯", name: "Benín", code: "+229" },
  { iso: "BY", flag: "🇧🇾", name: "Bielorrusia", code: "+375" },
  { iso: "BO", flag: "🇧🇴", name: "Bolivia", code: "+591" },
  { iso: "BA", flag: "🇧🇦", name: "Bosnia y Herzegovina", code: "+387" },
  { iso: "BW", flag: "🇧🇼", name: "Botsuana", code: "+267" },
  { iso: "BR", flag: "🇧🇷", name: "Brasil", code: "+55" },
  { iso: "BN", flag: "🇧🇳", name: "Brunéi", code: "+673" },
  { iso: "BG", flag: "🇧🇬", name: "Bulgaria", code: "+359" },
  { iso: "BF", flag: "🇧🇫", name: "Burkina Faso", code: "+226" },
  { iso: "BI", flag: "🇧🇮", name: "Burundi", code: "+257" },
  { iso: "BT", flag: "🇧🇹", name: "Bután", code: "+975" },
  { iso: "CV", flag: "🇨🇻", name: "Cabo Verde", code: "+238" },
  { iso: "KH", flag: "🇰🇭", name: "Camboya", code: "+855" },
  { iso: "CM", flag: "🇨🇲", name: "Camerún", code: "+237" },
  { iso: "CA", flag: "🇨🇦", name: "Canadá", code: "+1" },
  { iso: "QA", flag: "🇶🇦", name: "Catar", code: "+974" },
  { iso: "TD", flag: "🇹🇩", name: "Chad", code: "+235" },
  { iso: "CN", flag: "🇨🇳", name: "China", code: "+86" },
  { iso: "CY", flag: "🇨🇾", name: "Chipre", code: "+357" },
  { iso: "VA", flag: "🇻🇦", name: "Ciudad del Vaticano", code: "+379" },
  { iso: "KM", flag: "🇰🇲", name: "Comoras", code: "+269" },
  { iso: "CG", flag: "🇨🇬", name: "Congo", code: "+242" },
  { iso: "CD", flag: "🇨🇩", name: "Congo (Rep. Dem.)", code: "+243" },
  { iso: "KP", flag: "🇰🇵", name: "Corea del Norte", code: "+850" },
  { iso: "KR", flag: "🇰🇷", name: "Corea del Sur", code: "+82" },
  { iso: "CI", flag: "🇨🇮", name: "Costa de Marfil", code: "+225" },
  { iso: "CR", flag: "🇨🇷", name: "Costa Rica", code: "+506" },
  { iso: "HR", flag: "🇭🇷", name: "Croacia", code: "+385" },
  { iso: "CU", flag: "🇨🇺", name: "Cuba", code: "+53" },
  { iso: "CW", flag: "🇨🇼", name: "Curazao", code: "+599" },
  { iso: "DK", flag: "🇩🇰", name: "Dinamarca", code: "+45" },
  { iso: "DM", flag: "🇩🇲", name: "Dominica", code: "+1767" },
  { iso: "EG", flag: "🇪🇬", name: "Egipto", code: "+20" },
  { iso: "SV", flag: "🇸🇻", name: "El Salvador", code: "+503" },
  { iso: "AE", flag: "🇦🇪", name: "Emiratos Árabes Unidos", code: "+971" },
  { iso: "ER", flag: "🇪🇷", name: "Eritrea", code: "+291" },
  { iso: "SK", flag: "🇸🇰", name: "Eslovaquia", code: "+421" },
  { iso: "SI", flag: "🇸🇮", name: "Eslovenia", code: "+386" },
  { iso: "EE", flag: "🇪🇪", name: "Estonia", code: "+372" },
  { iso: "SZ", flag: "🇸🇿", name: "Esuatini", code: "+268" },
  { iso: "ET", flag: "🇪🇹", name: "Etiopía", code: "+251" },
  { iso: "PH", flag: "🇵🇭", name: "Filipinas", code: "+63" },
  { iso: "FI", flag: "🇫🇮", name: "Finlandia", code: "+358" },
  { iso: "FJ", flag: "🇫🇯", name: "Fiyi", code: "+679" },
  { iso: "FR", flag: "🇫🇷", name: "Francia", code: "+33" },
  { iso: "GA", flag: "🇬🇦", name: "Gabón", code: "+241" },
  { iso: "GM", flag: "🇬🇲", name: "Gambia", code: "+220" },
  { iso: "GE", flag: "🇬🇪", name: "Georgia", code: "+995" },
  { iso: "GH", flag: "🇬🇭", name: "Ghana", code: "+233" },
  { iso: "GI", flag: "🇬🇮", name: "Gibraltar", code: "+350" },
  { iso: "GD", flag: "🇬🇩", name: "Granada", code: "+1473" },
  { iso: "GR", flag: "🇬🇷", name: "Grecia", code: "+30" },
  { iso: "GL", flag: "🇬🇱", name: "Groenlandia", code: "+299" },
  { iso: "GT", flag: "🇬🇹", name: "Guatemala", code: "+502" },
  { iso: "GN", flag: "🇬🇳", name: "Guinea", code: "+224" },
  { iso: "GQ", flag: "🇬🇶", name: "Guinea Ecuatorial", code: "+240" },
  { iso: "GW", flag: "🇬🇼", name: "Guinea-Bisáu", code: "+245" },
  { iso: "GY", flag: "🇬🇾", name: "Guyana", code: "+592" },
  { iso: "HT", flag: "🇭🇹", name: "Haití", code: "+509" },
  { iso: "HN", flag: "🇭🇳", name: "Honduras", code: "+504" },
  { iso: "HK", flag: "🇭🇰", name: "Hong Kong", code: "+852" },
  { iso: "HU", flag: "🇭🇺", name: "Hungría", code: "+36" },
  { iso: "IN", flag: "🇮🇳", name: "India", code: "+91" },
  { iso: "ID", flag: "🇮🇩", name: "Indonesia", code: "+62" },
  { iso: "IQ", flag: "🇮🇶", name: "Irak", code: "+964" },
  { iso: "IR", flag: "🇮🇷", name: "Irán", code: "+98" },
  { iso: "IE", flag: "🇮🇪", name: "Irlanda", code: "+353" },
  { iso: "IS", flag: "🇮🇸", name: "Islandia", code: "+354" },
  { iso: "IL", flag: "🇮🇱", name: "Israel", code: "+972" },
  { iso: "IT", flag: "🇮🇹", name: "Italia", code: "+39" },
  { iso: "JM", flag: "🇯🇲", name: "Jamaica", code: "+1876" },
  { iso: "JP", flag: "🇯🇵", name: "Japón", code: "+81" },
  { iso: "JO", flag: "🇯🇴", name: "Jordania", code: "+962" },
  { iso: "KZ", flag: "🇰🇿", name: "Kazajistán", code: "+7" },
  { iso: "KE", flag: "🇰🇪", name: "Kenia", code: "+254" },
  { iso: "KG", flag: "🇰🇬", name: "Kirguistán", code: "+996" },
  { iso: "KI", flag: "🇰🇮", name: "Kiribati", code: "+686" },
  { iso: "XK", flag: "🇽🇰", name: "Kosovo", code: "+383" },
  { iso: "KW", flag: "🇰🇼", name: "Kuwait", code: "+965" },
  { iso: "LA", flag: "🇱🇦", name: "Laos", code: "+856" },
  { iso: "LS", flag: "🇱🇸", name: "Lesoto", code: "+266" },
  { iso: "LV", flag: "🇱🇻", name: "Letonia", code: "+371" },
  { iso: "LB", flag: "🇱🇧", name: "Líbano", code: "+961" },
  { iso: "LR", flag: "🇱🇷", name: "Liberia", code: "+231" },
  { iso: "LY", flag: "🇱🇾", name: "Libia", code: "+218" },
  { iso: "LI", flag: "🇱🇮", name: "Liechtenstein", code: "+423" },
  { iso: "LT", flag: "🇱🇹", name: "Lituania", code: "+370" },
  { iso: "LU", flag: "🇱🇺", name: "Luxemburgo", code: "+352" },
  { iso: "MO", flag: "🇲🇴", name: "Macao", code: "+853" },
  { iso: "MK", flag: "🇲🇰", name: "Macedonia del Norte", code: "+389" },
  { iso: "MG", flag: "🇲🇬", name: "Madagascar", code: "+261" },
  { iso: "MY", flag: "🇲🇾", name: "Malasia", code: "+60" },
  { iso: "MW", flag: "🇲🇼", name: "Malaui", code: "+265" },
  { iso: "MV", flag: "🇲🇻", name: "Maldivas", code: "+960" },
  { iso: "ML", flag: "🇲🇱", name: "Malí", code: "+223" },
  { iso: "MT", flag: "🇲🇹", name: "Malta", code: "+356" },
  { iso: "MA", flag: "🇲🇦", name: "Marruecos", code: "+212" },
  { iso: "MU", flag: "🇲🇺", name: "Mauricio", code: "+230" },
  { iso: "MR", flag: "🇲🇷", name: "Mauritania", code: "+222" },
  { iso: "FM", flag: "🇫🇲", name: "Micronesia", code: "+691" },
  { iso: "MD", flag: "🇲🇩", name: "Moldavia", code: "+373" },
  { iso: "MC", flag: "🇲🇨", name: "Mónaco", code: "+377" },
  { iso: "MN", flag: "🇲🇳", name: "Mongolia", code: "+976" },
  { iso: "ME", flag: "🇲🇪", name: "Montenegro", code: "+382" },
  { iso: "MZ", flag: "🇲🇿", name: "Mozambique", code: "+258" },
  { iso: "MM", flag: "🇲🇲", name: "Myanmar", code: "+95" },
  { iso: "NA", flag: "🇳🇦", name: "Namibia", code: "+264" },
  { iso: "NR", flag: "🇳🇷", name: "Nauru", code: "+674" },
  { iso: "NP", flag: "🇳🇵", name: "Nepal", code: "+977" },
  { iso: "NI", flag: "🇳🇮", name: "Nicaragua", code: "+505" },
  { iso: "NE", flag: "🇳🇪", name: "Níger", code: "+227" },
  { iso: "NG", flag: "🇳🇬", name: "Nigeria", code: "+234" },
  { iso: "NO", flag: "🇳🇴", name: "Noruega", code: "+47" },
  { iso: "NZ", flag: "🇳🇿", name: "Nueva Zelanda", code: "+64" },
  { iso: "OM", flag: "🇴🇲", name: "Omán", code: "+968" },
  { iso: "NL", flag: "🇳🇱", name: "Países Bajos", code: "+31" },
  { iso: "PK", flag: "🇵🇰", name: "Pakistán", code: "+92" },
  { iso: "PW", flag: "🇵🇼", name: "Palaos", code: "+680" },
  { iso: "PS", flag: "🇵🇸", name: "Palestina", code: "+970" },
  { iso: "PG", flag: "🇵🇬", name: "Papúa Nueva Guinea", code: "+675" },
  { iso: "PY", flag: "🇵🇾", name: "Paraguay", code: "+595" },
  { iso: "PL", flag: "🇵🇱", name: "Polonia", code: "+48" },
  { iso: "PT", flag: "🇵🇹", name: "Portugal", code: "+351" },
  { iso: "PR", flag: "🇵🇷", name: "Puerto Rico", code: "+1787" },
  { iso: "GB", flag: "🇬🇧", name: "Reino Unido", code: "+44" },
  { iso: "CF", flag: "🇨🇫", name: "República Centroafricana", code: "+236" },
  { iso: "CZ", flag: "🇨🇿", name: "República Checa", code: "+420" },
  { iso: "DO", flag: "🇩🇴", name: "República Dominicana", code: "+1809" },
  { iso: "RW", flag: "🇷🇼", name: "Ruanda", code: "+250" },
  { iso: "RO", flag: "🇷🇴", name: "Rumanía", code: "+40" },
  { iso: "RU", flag: "🇷🇺", name: "Rusia", code: "+7" },
  { iso: "WS", flag: "🇼🇸", name: "Samoa", code: "+685" },
  { iso: "KN", flag: "🇰🇳", name: "San Cristóbal y Nieves", code: "+1869" },
  { iso: "SM", flag: "🇸🇲", name: "San Marino", code: "+378" },
  { iso: "VC", flag: "🇻🇨", name: "San Vicente y las Granadinas", code: "+1784" },
  { iso: "LC", flag: "🇱🇨", name: "Santa Lucía", code: "+1758" },
  { iso: "ST", flag: "🇸🇹", name: "Santo Tomé y Príncipe", code: "+239" },
  { iso: "SN", flag: "🇸🇳", name: "Senegal", code: "+221" },
  { iso: "RS", flag: "🇷🇸", name: "Serbia", code: "+381" },
  { iso: "SC", flag: "🇸🇨", name: "Seychelles", code: "+248" },
  { iso: "SL", flag: "🇸🇱", name: "Sierra Leona", code: "+232" },
  { iso: "SG", flag: "🇸🇬", name: "Singapur", code: "+65" },
  { iso: "SY", flag: "🇸🇾", name: "Siria", code: "+963" },
  { iso: "SO", flag: "🇸🇴", name: "Somalia", code: "+252" },
  { iso: "LK", flag: "🇱🇰", name: "Sri Lanka", code: "+94" },
  { iso: "ZA", flag: "🇿🇦", name: "Sudáfrica", code: "+27" },
  { iso: "SD", flag: "🇸🇩", name: "Sudán", code: "+249" },
  { iso: "SS", flag: "🇸🇸", name: "Sudán del Sur", code: "+211" },
  { iso: "SE", flag: "🇸🇪", name: "Suecia", code: "+46" },
  { iso: "CH", flag: "🇨🇭", name: "Suiza", code: "+41" },
  { iso: "SR", flag: "🇸🇷", name: "Surinam", code: "+597" },
  { iso: "TH", flag: "🇹🇭", name: "Tailandia", code: "+66" },
  { iso: "TW", flag: "🇹🇼", name: "Taiwán", code: "+886" },
  { iso: "TZ", flag: "🇹🇿", name: "Tanzania", code: "+255" },
  { iso: "TJ", flag: "🇹🇯", name: "Tayikistán", code: "+992" },
  { iso: "TL", flag: "🇹🇱", name: "Timor Oriental", code: "+670" },
  { iso: "TG", flag: "🇹🇬", name: "Togo", code: "+228" },
  { iso: "TO", flag: "🇹🇴", name: "Tonga", code: "+676" },
  { iso: "TT", flag: "🇹🇹", name: "Trinidad y Tobago", code: "+1868" },
  { iso: "TN", flag: "🇹🇳", name: "Túnez", code: "+216" },
  { iso: "TM", flag: "🇹🇲", name: "Turkmenistán", code: "+993" },
  { iso: "TR", flag: "🇹🇷", name: "Turquía", code: "+90" },
  { iso: "TV", flag: "🇹🇻", name: "Tuvalu", code: "+688" },
  { iso: "UA", flag: "🇺🇦", name: "Ucrania", code: "+380" },
  { iso: "UG", flag: "🇺🇬", name: "Uganda", code: "+256" },
  { iso: "UY", flag: "🇺🇾", name: "Uruguay", code: "+598" },
  { iso: "UZ", flag: "🇺🇿", name: "Uzbekistán", code: "+998" },
  { iso: "VU", flag: "🇻🇺", name: "Vanuatu", code: "+678" },
  { iso: "VN", flag: "🇻🇳", name: "Vietnam", code: "+84" },
  { iso: "YE", flag: "🇾🇪", name: "Yemen", code: "+967" },
  { iso: "DJ", flag: "🇩🇯", name: "Yibuti", code: "+253" },
  { iso: "ZM", flag: "🇿🇲", name: "Zambia", code: "+260" },
  { iso: "ZW", flag: "🇿🇼", name: "Zimbabue", code: "+263" }
];

function populateCountrySelect(selectEl) {
  if (!selectEl) return;
  const suggestedGroup = document.createElement("optgroup");
  suggestedGroup.label = "Sugeridos";
  for (const c of SUGGESTED_COUNTRIES) {
    const opt = document.createElement("option");
    opt.value = `${c.iso}|${c.code}`;
    opt.textContent = `${c.flag} ${c.code} (${c.name})`;
    suggestedGroup.appendChild(opt);
  }

  const allGroup = document.createElement("optgroup");
  allGroup.label = "Todos los países";
  for (const c of ALL_OTHER_COUNTRIES) {
    const opt = document.createElement("option");
    opt.value = `${c.iso}|${c.code}`;
    opt.textContent = `${c.flag} ${c.code} — ${c.name}`;
    allGroup.appendChild(opt);
  }

  selectEl.replaceChildren(suggestedGroup, allGroup);
  selectEl.value = "VE|+58";
}

function setupPhoneCountrySelector() {
  populateCountrySelect(el.clientPhoneCode);
  populateCountrySelect(el.envioPhoneCode);
}

function formatPhoneWithCountryCode(selectedValue, rawInput) {
  const raw = rawInput.trim();
  if (!raw) return "";
  if (raw.startsWith("+")) return raw;
  const code = (selectedValue.split("|")[1] || "+58").trim();
  const localNum = code === "+58" && raw.startsWith("0") && raw.length > 1
    ? (raw.replace(/^0+/, "") || raw)
    : raw;
  return `${code} ${localNum}`.trim();
}

function formatMoney(value) {
  const num = Number.isFinite(value) ? value : 0;
  return `€${num.toFixed(2)}`;
}

function normalizePhoneDigits(raw) {
  return String(raw || "").replace(/\D/g, "");
}

function clearFieldError(inputEl, errorEl) {
  if (inputEl) inputEl.classList.remove("is-invalid");
  if (errorEl) {
    errorEl.textContent = "";
    errorEl.classList.add("hidden");
  }
}

function showFieldError(inputEl, errorEl, msg) {
  if (inputEl) inputEl.classList.add("is-invalid");
  if (errorEl) {
    errorEl.textContent = msg;
    errorEl.classList.remove("hidden");
  }
}

function clearAllInlineErrors() {
  clearFieldError(el.clientName, el.errClientName);
  clearFieldError(el.clientPhone, el.errClientPhone);
  clearFieldError(el.deliveryManualAddress, el.errDeliveryManual);
  clearFieldError(null, el.errDelivery);
  clearFieldError(null, el.errEnvioCourier);
  clearFieldError(el.envioNombre, el.errEnvioNombre);
  clearFieldError(el.envioApellido, el.errEnvioApellido);
  clearFieldError(el.envioCedula, el.errEnvioCedula);
  clearFieldError(el.envioTelefono, el.errEnvioTelefono);
  clearFieldError(el.envioOficina, el.errEnvioOficina);
  clearFieldError(el.abonoUsdInput, el.errAbonoInput);
  clearFieldError(el.paymentRefInput, el.errPaymentRef);
  setFormError("");
}

function showMessage(title, body) {
  el.loadingView.classList.add("hidden");
  el.storeView.classList.add("hidden");
  el.successView.classList.add("hidden");
  el.stickyBar.classList.add("hidden");
  el.messageTitle.textContent = title;
  el.messageBody.textContent = body;
  el.messageView.classList.remove("hidden");
}

function setFormError(msg) {
  if (!msg) {
    el.formError.classList.add("hidden");
    el.formError.textContent = "";
  } else {
    el.formError.textContent = msg;
    el.formError.classList.remove("hidden");
    el.formError.scrollIntoView({ behavior: "smooth", block: "nearest" });
  }
}

function generateOrderId() {
  const bytes = new Uint8Array(6);
  crypto.getRandomValues(bytes);
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
  return `web_${Date.now()}_${hex}`;
}

function formatOrderCode(orderId) {
  const suffix = String(orderId || "").slice(-6).toUpperCase();
  return `GM-${suffix}`;
}

function getSelectedItems() {
  const list = [];
  for (const line of state.cartItems) {
    if (!(line.qty > 0)) continue;
    const product = getProductById(line.localId);
    if (!product) continue;
    list.push({ product, qty: line.qty, line });
  }
  return list;
}

function addNewProductCombination(localId) {
  const product = getProductById(localId);
  if (!product) return;
  if (state.cartItems.length >= 30) {
    setFormError("Puedes incluir hasta 30 líneas distintas por pedido.");
    return;
  }
  const defaults = getDefaultLineOptions(product);
  let key = buildVariantKey(localId, defaults.colorId, defaults.genero, defaults.pliegue);
  // If that default combo already exists, add a clean blank combination so user can pick another color/gender
  if (state.cartItems.some((item) => item.key === key)) {
    const emptyColor = "";
    const emptyGender = getRequiredOptionSpecs(product).enabledGenders.length === 1 ? defaults.genero : "";
    const emptyPleat = getRequiredOptionSpecs(product).enabledPleats.length === 1 ? defaults.pliegue : "";
    key = buildVariantKey(localId, emptyColor, emptyGender, emptyPleat);
    if (state.cartItems.some((item) => item.key === key)) {
      const existing = state.cartItems.find((item) => item.key === key);
      if (existing) {
        state.activeEditKey.set(localId, existing.key);
        const openMissing = getMissingOptionsForLine(existing, product);
        const hint = openMissing.length > 0
          ? formatMissingOptionsLabel(openMissing, product)
          : "Primero completa las opciones de la combinación que ya tienes abierta";
        setFormError(`${hint} antes de agregar otra combinación.`);
        updateProductCardDom(localId);
        return;
      }
    }
    state.cartItems.push({
      key,
      localId,
      qty: 1,
      colorId: emptyColor,
      genero: emptyGender,
      pliegue: emptyPleat
    });
  } else {
    state.cartItems.push({
      key,
      localId,
      qty: 1,
      colorId: defaults.colorId,
      genero: defaults.genero,
      pliegue: defaults.pliegue
    });
  }
  state.activeEditKey.set(localId, key);
  setFormError("");
  updateProductCardDom(localId);
  renderCart();
  scheduleSaveDraft();
}

function updateLineQty(lineKey, delta) {
  const idx = state.cartItems.findIndex((item) => item.key === lineKey);
  if (idx < 0) return;
  const line = state.cartItems[idx];
  const next = Math.max(0, Math.min(500, line.qty + delta));
  const localId = line.localId;
  if (next === 0) {
    state.cartItems.splice(idx, 1);
    const remaining = getProductLines(localId);
    if (remaining.length > 0) {
      state.activeEditKey.set(localId, remaining[0].key);
    } else {
      state.activeEditKey.delete(localId);
    }
  } else {
    line.qty = next;
  }
  setFormError("");
  updateProductCardDom(localId);
  renderCart();
  scheduleSaveDraft();
}

function removeLineByKey(lineKey) {
  const idx = state.cartItems.findIndex((item) => item.key === lineKey);
  if (idx < 0) return;
  const localId = state.cartItems[idx].localId;
  state.cartItems.splice(idx, 1);
  const remaining = getProductLines(localId);
  if (remaining.length > 0) {
    state.activeEditKey.set(localId, remaining[0].key);
  } else {
    state.activeEditKey.delete(localId);
  }
  setFormError("");
  updateProductCardDom(localId);
  renderCart();
  scheduleSaveDraft();
}

function updateQty(localId, delta) {
  const activeLine = getProductActiveLine(localId);
  if (activeLine) {
    updateLineQty(activeLine.key, delta);
  } else if (delta > 0) {
    addNewProductCombination(localId);
  }
}

function buildProductCardElement(product) {
  const lines = getProductLines(product.localId);
  const totalQty = lines.reduce((sum, l) => sum + l.qty, 0);
  const activeLine = getProductActiveLine(product.localId);

  const card = document.createElement("article");
  card.className = totalQty > 0 ? "product-card selected" : "product-card";
  card.dataset.localId = String(product.localId);

  const main = document.createElement("div");
  main.className = "product-main";

  if (product.imagenDataUrl) {
    const thumb = document.createElement("img");
    thumb.className = "product-thumb";
    thumb.src = product.imagenDataUrl;
    thumb.alt = product.nombre;
    thumb.loading = "lazy";
    main.appendChild(thumb);
  } else {
    const emptyThumb = document.createElement("div");
    emptyThumb.className = "product-thumb-empty";
    emptyThumb.setAttribute("aria-hidden", "true");
    emptyThumb.innerHTML =
      '<svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M6 3h12l3 5-4 2-1-2v13H8V8L7 10 3 8l3-5z"/></svg>';
    main.appendChild(emptyThumb);
  }

  const top = document.createElement("div");
  top.className = "product-info";
  const productOv = getProductOverride(product);
  const productGenders = getEnabledGendersForProduct(product);
  const badgeText = (productOv && Array.isArray(productOv.generos)) || isMultiGenderLabel(product.genero)
    ? productGenders.join(" · ")
    : product.genero;
  if (badgeText) {
    const badge = document.createElement("span");
    badge.className = "product-badge";
    badge.textContent = badgeText;
    top.appendChild(badge);
  }
  const title = document.createElement("h3");
  title.className = "product-name";
  title.textContent = product.nombre;
  top.appendChild(title);
  main.appendChild(top);

  const footer = document.createElement("div");
  footer.className = "product-footer";

  const price = document.createElement("span");
  price.className = "product-price";
  price.textContent = formatMoney(getLineUnitPrice(activeLine, product));

  const stepper = document.createElement("div");
  stepper.className = "stepper";

  const minusBtn = document.createElement("button");
  minusBtn.type = "button";
  minusBtn.textContent = "−";
  minusBtn.setAttribute("aria-label", `Quitar ${product.nombre}`);
  minusBtn.disabled = totalQty === 0;
  minusBtn.addEventListener("click", () => updateQty(product.localId, -1));

  const countSpan = document.createElement("span");
  countSpan.textContent = String(totalQty);

  const plusBtn = document.createElement("button");
  plusBtn.type = "button";
  plusBtn.className = "plus";
  plusBtn.textContent = "+";
  plusBtn.setAttribute("aria-label", `Agregar ${product.nombre}`);
  plusBtn.addEventListener("click", () => updateQty(product.localId, 1));

  stepper.append(minusBtn, countSpan, plusBtn);
  footer.append(price, stepper);
  card.append(main, footer);

  if (totalQty > 0 && activeLine) {
    const specs = getRequiredOptionSpecs(product);
    const hasAnyOptions = specs.needsColor || specs.needsGender || specs.needsPleat;

    // Show list of multiple combinations when > 1 line exists for this product
    if (lines.length > 1) {
      const comboList = document.createElement("div");
      comboList.className = "product-combo-list";
      lines.forEach((l) => {
        const isCurrent = l.key === activeLine.key;
        const row = document.createElement("div");
        row.className = "product-combo-chip-row";
        if (isCurrent) {
          row.style.borderColor = "var(--primary)";
          row.style.background = "var(--surface-alt)";
        }

        const meta = document.createElement("div");
        meta.className = "product-combo-meta";
        meta.style.cursor = "pointer";
        const colorObj = getLineColorObj(l, product);
        if (colorObj) {
          const dot = document.createElement("span");
          dot.className = "cart-item-color-dot";
          dot.style.backgroundColor = colorObj.hex;
          meta.appendChild(dot);
        }
        const parts = formatLineVariantParts(l, product);
        const textSpan = document.createElement("span");
        textSpan.className = "combo-text";
        textSpan.textContent = `${l.qty}× ${parts.length > 0 ? parts.join(" • ") : "Elegir opciones…"}`;
        meta.appendChild(textSpan);
        meta.addEventListener("click", () => {
          state.activeEditKey.set(product.localId, l.key);
          updateProductCardDom(product.localId);
        });

        const delBtn = document.createElement("button");
        delBtn.type = "button";
        delBtn.className = "product-combo-remove";
        delBtn.textContent = "×";
        delBtn.setAttribute("aria-label", `Quitar combinación de ${product.nombre}`);
        delBtn.addEventListener("click", () => removeLineByKey(l.key));

        row.append(meta, delBtn);
        comboList.appendChild(row);
      });
      card.appendChild(comboList);
    }

    if (hasAnyOptions) {
      const missing = getMissingOptionsForLine(activeLine, product);
      const panel = document.createElement("div");
      panel.className = "variant-panel";

      if (lines.length > 1) {
        const editBanner = document.createElement("p");
        editBanner.className = "variant-group-label";
        editBanner.style.color = "var(--primary)";
        editBanner.textContent = `Editando combinación (${activeLine.qty}×):`;
        panel.appendChild(editBanner);
      }

      if (specs.needsColor) {
        const label = document.createElement("p");
        label.className = missing.includes("color") ? "variant-group-label missing" : "variant-group-label";
        label.textContent = "Colores disponibles";
        panel.appendChild(label);

        const wrap = document.createElement("div");
        wrap.className = "variant-chips-wrap";
        for (const color of specs.enabledColors) {
          const btn = document.createElement("button");
          btn.type = "button";
          btn.className = activeLine.colorId === color.id ? "swatch-chip active" : "swatch-chip";
          btn.setAttribute("aria-pressed", activeLine.colorId === color.id ? "true" : "false");
          const dot = document.createElement("span");
          dot.className = color.hex.toUpperCase() === "#FFFFFF" ? "swatch-dot light" : "swatch-dot";
          dot.style.backgroundColor = color.hex;
          const txt = document.createElement("span");
          txt.textContent = color.nombre;
          btn.append(dot, txt);
          btn.title = `${color.nombre} (${color.acabado})`;
          btn.addEventListener("click", () => setVariantFieldOnActiveLine(product.localId, "colorId", color.id));
          wrap.appendChild(btn);
        }
        panel.appendChild(wrap);
      }

      if (specs.needsGender) {
        const label = document.createElement("p");
        label.className = missing.includes("genero") ? "variant-group-label missing" : "variant-group-label";
        label.textContent = "¿Para quién es?";
        panel.appendChild(label);

        const wrap = document.createElement("div");
        wrap.className = "variant-chips-wrap";
        for (const gen of specs.enabledGenders) {
          const btn = document.createElement("button");
          btn.type = "button";
          btn.className = activeLine.genero === gen ? "variant-chip active" : "variant-chip";
          btn.setAttribute("aria-pressed", activeLine.genero === gen ? "true" : "false");
          const overridePrice = getPriceOverrideForProduct(product, gen);
          btn.textContent = overridePrice !== null ? `${gen} • ${formatMoney(overridePrice)}` : gen;
          btn.addEventListener("click", () => setVariantFieldOnActiveLine(product.localId, "genero", gen));
          wrap.appendChild(btn);
        }
        panel.appendChild(wrap);
      }

      if (specs.needsPleat) {
        const label = document.createElement("p");
        label.className = missing.includes("pliegue") ? "variant-group-label missing" : "variant-group-label";
        label.textContent = "Tipo de pliegue";
        panel.appendChild(label);

        const wrap = document.createElement("div");
        wrap.className = "variant-chips-wrap";
        for (const pliegue of specs.enabledPleats) {
          const btn = document.createElement("button");
          btn.type = "button";
          btn.className = activeLine.pliegue === pliegue ? "variant-chip active" : "variant-chip";
          btn.setAttribute("aria-pressed", activeLine.pliegue === pliegue ? "true" : "false");
          btn.textContent = pliegue;
          btn.addEventListener("click", () => setVariantFieldOnActiveLine(product.localId, "pliegue", pliegue));
          wrap.appendChild(btn);
        }
        panel.appendChild(wrap);
      }

      card.appendChild(panel);

      const addComboBtn = document.createElement("button");
      addComboBtn.type = "button";
      addComboBtn.className = "product-add-combo-btn";
      addComboBtn.textContent = "+ Añadir otra combinación";
      addComboBtn.addEventListener("click", () => addNewProductCombination(product.localId));
      card.appendChild(addComboBtn);
    }
  }

  return card;
}

function updateProductCardDom(localId) {
  const product = getProductById(localId);
  if (!product) return;
  const existingCard = el.catalogGrid.querySelector(`.product-card[data-local-id="${localId}"]`);
  if (!existingCard) {
    renderCatalog();
    return;
  }
  const freshCard = buildProductCardElement(product);
  existingCard.replaceWith(freshCard);
}

function renderCatalog() {
  el.catalogGrid.replaceChildren();
  const term = state.search.trim().toLowerCase();
  const filtered = state.products.filter((p) => {
    if (!term) return true;
    const enabledGenders = getEnabledGendersForProduct(p);
    return (
      p.nombre.toLowerCase().includes(term) ||
      p.genero.toLowerCase().includes(term) ||
      enabledGenders.some((g) => g.toLowerCase().includes(term))
    );
  });

  if (state.products.length === 0) {
    el.emptyCatalog.classList.remove("hidden");
    return;
  }
  el.emptyCatalog.classList.add("hidden");

  if (filtered.length === 0) {
    const empty = document.createElement("div");
    empty.className = "card status-box";
    empty.style.gridColumn = "1 / -1";
    const p = document.createElement("p");
    p.textContent = "No encontramos productos con ese nombre.";
    empty.appendChild(p);
    el.catalogGrid.appendChild(empty);
    return;
  }

  for (const product of filtered) {
    el.catalogGrid.appendChild(buildProductCardElement(product));
  }
}

function formatDeliveryLabel(method, envioEmpresa = "") {
  if (method === "delivery") return "Delivery";
  if (method === "envio_nacional") {
    const courier = formatCourierLabel(envioEmpresa);
    return courier ? `Envío nacional (${courier})` : "Envío nacional";
  }
  return "Retiro en persona";
}

function formatCourierLabel(code) {
  const normalized = String(code || "").trim().toLowerCase();
  if (normalized === "mrw") return "MRW";
  if (normalized === "tealca") return "Tealca";
  if (normalized === "zoom") return "Zoom";
  return "";
}

function formatPaymentModeLabel(mode) {
  if (mode === "pago_completo") return "Pago completo (Fabricación inmediata)";
  if (mode === "abono") return "Abono parcial";
  return "Pagar luego";
}

function formatPaymentChannelLabel(channel) {
  if (channel === "pago_movil") return "Pago Móvil";
  if (channel === "banco_nacional") return "Banco Nacional";
  if (channel === "binance") return "Binance Pay";
  return "";
}

function formatBs(usdAmount) {
  if (!Number.isFinite(state.bcvEuroRate) || state.bcvEuroRate <= 0) return "";
  const bs = (Number.isFinite(usdAmount) ? usdAmount : 0) * state.bcvEuroRate;
  return `Bs. ${bs.toLocaleString("es-VE", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}

function calcBsNumeric(usdAmount) {
  if (!Number.isFinite(state.bcvEuroRate) || state.bcvEuroRate <= 0) return 0;
  const bs = (Number.isFinite(usdAmount) ? usdAmount : 0) * state.bcvEuroRate;
  return Number(bs.toFixed(2));
}

function getSubtotalUsd() {
  return Number(
    getSelectedItems().reduce((sum, x) => sum + x.qty * getLineUnitPrice(x.line, x.product), 0).toFixed(2)
  );
}

function getDeliveryFeeUsd() {
  if (state.deliveryMethod !== "delivery") return 0;
  if (!state.deliveryQuoteReady || !Number.isFinite(state.deliveryCostoUsd)) return 0;
  return Number(Math.max(0, state.deliveryCostoUsd).toFixed(2));
}

function getCartTotalUsd() {
  return Number((getSubtotalUsd() + getDeliveryFeeUsd()).toFixed(2));
}

function getPayableUsd(totalAmount) {
  if (state.paymentMode === "pago_completo") return Number(totalAmount.toFixed(2));
  if (state.paymentMode === "abono") {
    const parsed = parseFloat(String(state.abonoUsdInput || "").replace(",", "."));
    return Number.isFinite(parsed) && parsed > 0 ? Number(parsed.toFixed(2)) : 0;
  }
  return 0;
}

function hasValidWorkshopLocation() {
  const loc = state.workshopLocation;
  return Boolean(
    loc &&
    Number.isFinite(loc.lat) &&
    Number.isFinite(loc.lng) &&
    loc.lat >= -90 && loc.lat <= 90 &&
    loc.lng >= -180 && loc.lng <= 180 &&
    (loc.lat !== 0 || loc.lng !== 0)
  );
}

function canUseAutoDeliveryMap() {
  return hasValidWorkshopLocation();
}

function loadLeafletScriptUrl(url) {
  return new Promise((resolve, reject) => {
    const script = document.createElement("script");
    script.src = url;
    script.async = true;
    script.crossOrigin = "";
    script.onload = () => {
      if (window.L) resolve(window.L);
      else reject(new Error("LEAFLET_GLOBAL_MISSING"));
    };
    script.onerror = () => reject(new Error("LEAFLET_SCRIPT_ERROR"));
    document.head.appendChild(script);
  });
}

function loadLeafletApi() {
  if (window.L && typeof window.L.map === "function") {
    return Promise.resolve(window.L);
  }
  if (leafletLoadPromise) return leafletLoadPromise;
  leafletLoadPromise = (async () => {
    const urls = [
      "https://unpkg.com/leaflet@1.9.4/dist/leaflet.js",
      "https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.js"
    ];
    for (const url of urls) {
      try {
        return await loadLeafletScriptUrl(url);
      } catch (_) {
        // Try fallback CDN
      }
    }
    leafletLoadPromise = null;
    throw new Error("LEAFLET_LOAD_FAILED");
  })();
  return leafletLoadPromise;
}

function setDeliveryLoading(loading) {
  state.deliveryLoading = Boolean(loading);
  if (el.deliveryLoadingBar) {
    el.deliveryLoadingBar.classList.toggle("hidden", !state.deliveryLoading);
  }
}

function setDeliveryRouteError(msg) {
  if (!msg) {
    el.deliveryRouteError.classList.add("hidden");
    el.deliveryRouteError.textContent = "";
  } else {
    el.deliveryRouteError.textContent = msg;
    el.deliveryRouteError.classList.remove("hidden");
  }
}

function hideDeliverySearchResults() {
  el.deliverySearchResults.classList.add("hidden");
  el.deliverySearchResults.replaceChildren();
}

function renderDeliveryQuoteCard() {
  if (state.deliveryMethod !== "delivery" || !state.deliveryQuoteReady) {
    el.deliveryQuoteCard.classList.add("hidden");
    return;
  }
  const feeUsd = getDeliveryFeeUsd();
  const bsStr = formatBs(feeUsd);
  el.deliveryQuotePrice.textContent = bsStr
    ? `Delivery: ${formatMoney(feeUsd)} (${bsStr})`
    : `Delivery: ${formatMoney(feeUsd)}`;
  el.deliveryQuoteEta.textContent = state.deliveryEtaText || "Calculado según ruta por calles";
  el.deliveryQuoteAddress.textContent = state.deliveryDireccion
    ? `Destino: ${state.deliveryDireccion}`
    : "";
  el.deliveryQuoteCard.classList.remove("hidden");
}

function formatEtaMinutes(seconds) {
  if (!Number.isFinite(seconds) || seconds <= 0) return "";
  const mins = Math.max(1, Math.round(seconds / 60));
  return `Tiempo estimado de recorrido: ~${mins} min`;
}

function clearRouteVisuals() {
  if (routePolyline && deliveryMapInstance) {
    deliveryMapInstance.removeLayer(routePolyline);
    routePolyline = null;
  }
}

function drawLeafletRoute(coordinatesLatLng, origin, dest) {
  if (!deliveryMapInstance || !window.L) return;
  clearRouteVisuals();
  if (Array.isArray(coordinatesLatLng) && coordinatesLatLng.length > 1) {
    routePolyline = window.L.polyline(coordinatesLatLng, {
      color: "#145374",
      weight: 5,
      opacity: 0.9
    }).addTo(deliveryMapInstance);
    deliveryMapInstance.fitBounds(routePolyline.getBounds(), { padding: [36, 36] });
  } else {
    const bounds = window.L.latLngBounds([
      [origin.lat, origin.lng],
      [dest.lat, dest.lng]
    ]);
    deliveryMapInstance.fitBounds(bounds, { padding: [36, 36] });
  }
}

async function computeTrafficRoute(origin, dest) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 9000);
  try {
    const url =
      `https://router.project-osrm.org/route/v1/driving/` +
      `${origin.lng},${origin.lat};${dest.lng},${dest.lat}` +
      `?overview=full&geometries=geojson`;
    const res = await fetch(url, { signal: controller.signal });
    if (!res.ok) {
      throw new Error(`OSRM_HTTP_${res.status}`);
    }
    const data = await res.json();
    const route = data && data.code === "Ok" && Array.isArray(data.routes) ? data.routes[0] : null;
    if (!route || !Number.isFinite(Number(route.distance))) {
      throw new Error("ROUTE_NO_DISTANCE");
    }
    const coords = route.geometry && Array.isArray(route.geometry.coordinates)
      ? route.geometry.coordinates.map(([lng, lat]) => [lat, lng])
      : [];
    return {
      distanceMeters: Number(route.distance),
      durationSeconds: Number(route.duration || 0),
      coordinatesLatLng: coords
    };
  } finally {
    clearTimeout(timer);
  }
}

async function reverseGeocodeLatLng(lat, lng) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 6000);
  try {
    const url =
      `https://nominatim.openstreetmap.org/reverse?format=jsonv2` +
      `&lat=${encodeURIComponent(lat)}&lon=${encodeURIComponent(lng)}&accept-language=es`;
    const res = await fetch(url, { signal: controller.signal });
    if (!res.ok) return "";
    const data = await res.json();
    return data && data.display_name ? String(data.display_name) : "";
  } catch (_) {
    return "";
  } finally {
    clearTimeout(timer);
  }
}

function parseDirectCoordinatesText(text) {
  const clean = String(text || "").trim();
  if (!clean) return null;
  const patterns = [
    /@(-?\d{1,3}(?:\.\d+)?)\s*,\s*(-?\d{1,3}(?:\.\d+)?)/,
    /[?&](?:q|query|ll|mlat)=(-?\d{1,3}(?:\.\d+)?)\s*[,&]\s*(?:mlon=)?(-?\d{1,3}(?:\.\d+)?)/,
    /^\s*(-?\d{1,3}(?:\.\d+)?)\s*,\s*(-?\d{1,3}(?:\.\d+)?)\s*$/
  ];
  for (const rx of patterns) {
    const m = clean.match(rx);
    if (!m) continue;
    const lat = Number(m[1]);
    const lng = Number(m[2]);
    if (
      Number.isFinite(lat) && Number.isFinite(lng) &&
      lat >= -90 && lat <= 90 &&
      lng >= -180 && lng <= 180 &&
      (lat !== 0 || lng !== 0)
    ) {
      return { lat, lng };
    }
  }
  return null;
}

async function searchDeliveryAddress(autoSelectFirst = false) {
  const query = el.deliveryAddressInput.value.trim();
  if (query.length < 3) {
    hideDeliverySearchResults();
    return;
  }

  const directCoords = parseDirectCoordinatesText(query);
  if (directCoords) {
    hideDeliverySearchResults();
    await selectDeliveryDestination(directCoords.lat, directCoords.lng);
    return;
  }

  setDeliveryRouteError("");
  el.deliverySearchBtn.disabled = true;
  const prevBtn = el.deliverySearchBtn.textContent;
  el.deliverySearchBtn.textContent = "Buscando…";

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 7000);
  try {
    let viewboxParam = "";
    if (hasValidWorkshopLocation()) {
      const d = 0.35;
      const lat = Number(state.workshopLocation.lat);
      const lng = Number(state.workshopLocation.lng);
      viewboxParam = `&viewbox=${lng - d},${lat + d},${lng + d},${lat - d}`;
    }
    const url =
      `https://nominatim.openstreetmap.org/search?format=jsonv2&limit=5&accept-language=es` +
      `&q=${encodeURIComponent(query)}${viewboxParam}`;
    const res = await fetch(url, { signal: controller.signal });
    if (!res.ok) throw new Error("NOMINATIM_HTTP");
    const items = await res.json();

    el.deliverySearchResults.replaceChildren();
    if (!Array.isArray(items) || items.length === 0) {
      hideDeliverySearchResults();
      if (autoSelectFirst) {
        setDeliveryRouteError(
          "No encontramos esa dirección exacta. Prueba con el nombre de tu urbanización/ciudad o toca el pin en el mapa."
        );
      }
      return;
    }

    if (autoSelectFirst && items.length === 1) {
      hideDeliverySearchResults();
      const only = items[0];
      await selectDeliveryDestination(Number(only.lat), Number(only.lon), only.display_name || query);
      return;
    }

    for (const item of items) {
      const lat = Number(item.lat);
      const lon = Number(item.lon);
      const label = String(item.display_name || query);
      if (!Number.isFinite(lat) || !Number.isFinite(lon)) continue;
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "map-search-item";
      btn.textContent = label;
      btn.addEventListener("click", () => {
        hideDeliverySearchResults();
        el.deliveryAddressInput.value = label;
        selectDeliveryDestination(lat, lon, label);
      });
      el.deliverySearchResults.appendChild(btn);
    }
    el.deliverySearchResults.classList.remove("hidden");
  } catch (_) {
    hideDeliverySearchResults();
    if (autoSelectFirst) {
      setDeliveryRouteError("No pudimos buscar la dirección ahora. Toca o arrastra el pin directo en el mapa.");
    }
  } finally {
    clearTimeout(timer);
    el.deliverySearchBtn.disabled = false;
    el.deliverySearchBtn.textContent = prevBtn;
  }
}

function placeOrMoveCustomerMarker(lat, lng) {
  if (!deliveryMapInstance || !window.L) return;
  if (!customerMarker) {
    const customerIcon = window.L.divIcon({
      className: "",
      html: '<div class="leaflet-pin-customer" title="Tu ubicación">Tú</div>',
      iconSize: [28, 28],
      iconAnchor: [14, 14]
    });
    customerMarker = window.L.marker([lat, lng], {
      draggable: true,
      icon: customerIcon
    }).addTo(deliveryMapInstance);
    customerMarker.on("dragend", () => {
      const pos = customerMarker.getLatLng();
      if (pos) {
        selectDeliveryDestination(pos.lat, pos.lng);
      }
    });
  } else {
    customerMarker.setLatLng([lat, lng]);
    if (!deliveryMapInstance.hasLayer(customerMarker)) {
      customerMarker.addTo(deliveryMapInstance);
    }
  }
}

async function selectDeliveryDestination(lat, lng, providedAddress = "") {
  if (!hasValidWorkshopLocation()) return;
  hideDeliverySearchResults();
  setDeliveryRouteError("");
  clearFieldError(null, el.errDelivery);
  setFormError("");
  const prevFee = getDeliveryFeeUsd();
  state.deliveryLat = Number(lat);
  state.deliveryLng = Number(lng);
  state.deliveryQuoteReady = false;
  setDeliveryLoading(true);
  renderDeliveryQuoteCard();

  placeOrMoveCustomerMarker(state.deliveryLat, state.deliveryLng);

  const resolvedAddress = providedAddress.trim() ||
    (await reverseGeocodeLatLng(state.deliveryLat, state.deliveryLng)) ||
    `${state.deliveryLat.toFixed(5)}, ${state.deliveryLng.toFixed(5)}`;
  state.deliveryDireccion = resolvedAddress.slice(0, 300);
  if (!providedAddress && el.deliveryAddressInput) {
    el.deliveryAddressInput.value = state.deliveryDireccion;
  }

  try {
    const origin = {
      lat: Number(state.workshopLocation.lat),
      lng: Number(state.workshopLocation.lng)
    };
    const dest = { lat: state.deliveryLat, lng: state.deliveryLng };
    const route = await computeTrafficRoute(origin, dest);
    // Base client-side delivery estimate (validated again when imported into the Android app)
    const km = Math.max(0, route.distanceMeters / 1000);
    const computedFee = km > 0 ? Math.max(1.5, km / 2) : 0;
    state.deliveryDistanciaKm = Number(km.toFixed(2));
    state.deliveryCostoUsd = Number(computedFee.toFixed(2));
    state.deliveryEtaText = formatEtaMinutes(route.durationSeconds);
    state.deliveryQuoteReady = true;

    if (km > 60) {
      setDeliveryRouteError(
        "Esta ubicación está bastante retirada del taller. Si estás en otra ciudad, te recomendamos elegir «Envío nacional»."
      );
    }

    const newFee = getDeliveryFeeUsd();
    if (state.paymentMode === "pago_completo" && Math.abs(newFee - prevFee) >= 0.01) {
      state.lastPaymentModeTotalAtDeliveryAlert = getCartTotalUsd();
    }

    drawLeafletRoute(route.coordinatesLatLng, origin, dest);
    renderDeliveryQuoteCard();
    renderCart();
    scheduleSaveDraft();
  } catch (err) {
    console.error(err);
    state.deliveryCostoUsd = 0;
    state.deliveryDistanciaKm = 0;
    state.deliveryEtaText = "";
    state.deliveryQuoteReady = false;
    clearRouteVisuals();
    renderDeliveryQuoteCard();
    renderCart();
    setDeliveryRouteError(
      "No pudimos calcular la ruta hasta ese punto. Intenta elegir otra dirección o mover el pin a una calle cercana."
    );
  } finally {
    setDeliveryLoading(false);
  }
}

async function ensureDeliveryMapInitialized() {
  if (!canUseAutoDeliveryMap()) {
    el.deliveryMapsWrap.classList.add("hidden");
    el.deliveryManualWrap.classList.remove("hidden");
    el.deliveryConfigWarning.textContent =
      "El taller aún no ha fijado su ubicación de origen en la app. Escribe tu dirección exacta para coordinar el Delivery.";
    el.deliveryConfigWarning.classList.remove("hidden");
    return;
  }

  el.deliveryConfigWarning.classList.add("hidden");
  el.deliveryMapsWrap.classList.remove("hidden");
  el.deliveryManualWrap.classList.add("hidden");

  try {
    const L = await loadLeafletApi();
    const origin = {
      lat: Number(state.workshopLocation.lat),
      lng: Number(state.workshopLocation.lng)
    };

    if (!deliveryMapInstance) {
      deliveryMapInstance = L.map(el.deliveryMap, {
        center: [origin.lat, origin.lng],
        zoom: 13
      });

      L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
        maxZoom: 19,
        attribution: "&copy; OpenStreetMap"
      }).addTo(deliveryMapInstance);

      const workshopIcon = L.divIcon({
        className: "",
        html: '<div class="leaflet-pin-workshop" title="Taller">T</div>',
        iconSize: [30, 30],
        iconAnchor: [15, 15]
      });
      workshopMarker = L.marker([origin.lat, origin.lng], {
        icon: workshopIcon
      }).addTo(deliveryMapInstance);
      workshopMarker.bindTooltip(state.storeName || "Taller", { direction: "top" });

      deliveryMapInstance.on("click", (evt) => {
        if (!evt || !evt.latlng) return;
        selectDeliveryDestination(evt.latlng.lat, evt.latlng.lng);
      });
    } else {
      if (workshopMarker) workshopMarker.setLatLng([origin.lat, origin.lng]);
      if (!state.deliveryQuoteReady) {
        deliveryMapInstance.setView([origin.lat, origin.lng], 13);
      }
    }
    setTimeout(() => {
      if (deliveryMapInstance) deliveryMapInstance.invalidateSize();
    }, 120);
  } catch (err) {
    console.error(err);
    el.deliveryMapsWrap.classList.add("hidden");
    el.deliveryManualWrap.classList.remove("hidden");
    el.deliveryConfigWarning.textContent =
      "No pudimos cargar el mapa en este momento. Escribe tu dirección exacta y coordinaremos el envío contigo.";
    el.deliveryConfigWarning.classList.remove("hidden");
  }
}

function requestCustomerBrowserGps() {
  if (!navigator.geolocation) {
    setDeliveryRouteError("Tu navegador no soporta geolocalización. Busca tu dirección o toca en el mapa.");
    return;
  }
  setDeliveryRouteError("");
  el.deliveryGpsBtn.disabled = true;
  const prevTxt = el.deliveryGpsBtn.textContent;
  el.deliveryGpsBtn.textContent = "Ubicando…";
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      el.deliveryGpsBtn.disabled = false;
      el.deliveryGpsBtn.textContent = prevTxt;
      selectDeliveryDestination(pos.coords.latitude, pos.coords.longitude);
    },
    () => {
      el.deliveryGpsBtn.disabled = false;
      el.deliveryGpsBtn.textContent = prevTxt;
      setDeliveryRouteError(
        "No pudimos obtener tu GPS. Permite el acceso a ubicación o selecciona tu punto directo en el mapa."
      );
    },
    { enableHighAccuracy: true, timeout: 10000, maximumAge: 60000 }
  );
}

function setCourier(courier) {
  const normalized = ["mrw", "tealca", "zoom"].includes(courier) ? courier : "";
  state.envioEmpresa = normalized;
  const cards = el.courierGroup.querySelectorAll("button[data-courier]");
  cards.forEach((btn) => {
    const active = btn.dataset.courier === normalized;
    btn.classList.toggle("active", active);
    btn.setAttribute("aria-checked", active ? "true" : "false");
  });
  const hasCourier = normalized.length > 0;
  el.envioFieldsWrap.classList.toggle("hidden", !hasCourier);
  if (hasCourier) {
    const label = formatCourierLabel(normalized);
    el.envioOficina.placeholder = `Oficina ${label} donde quieres que llegue (ej. Chacao, Av. Principal…)`;
    clearFieldError(null, el.errEnvioCourier);
  }
  setFormError("");
}

function setupCourierSelector() {
  const cards = el.courierGroup.querySelectorAll("button[data-courier]");
  cards.forEach((btn) => {
    btn.addEventListener("click", () => {
      setCourier(btn.dataset.courier);
      scheduleSaveDraft();
    });
  });
  if (el.envioCopyContactBtn) {
    el.envioCopyContactBtn.addEventListener("click", () => {
      const fullName = el.clientName.value.trim();
      if (fullName) {
        const parts = fullName.split(/\s+/);
        el.envioNombre.value = parts[0] || "";
        if (parts.length > 1) {
          el.envioApellido.value = parts.slice(1).join(" ");
        }
        clearFieldError(el.envioNombre, el.errEnvioNombre);
        if (el.envioApellido.value.trim()) {
          clearFieldError(el.envioApellido, el.errEnvioApellido);
        }
      }
      if (el.envioPhoneCode && el.clientPhoneCode) {
        el.envioPhoneCode.value = el.clientPhoneCode.value;
      }
      if (el.clientPhone.value.trim()) {
        el.envioTelefono.value = el.clientPhone.value.trim();
        clearFieldError(el.envioTelefono, el.errEnvioTelefono);
      }
      scheduleSaveDraft();
    });
  }
}

function getAvailablePaymentTabs() {
  const tabs = [];
  if (state.paymentMethods.pagosMoviles.length > 0) {
    tabs.push({ id: "pago_movil", label: "📱 Pago móvil" });
  }
  if (state.paymentMethods.cuentasNacionales.length > 0) {
    tabs.push({ id: "banco_nacional", label: "🏦 Banco Nacional" });
  }
  if (state.paymentMethods.binance) {
    tabs.push({
      id: "binance",
      label: "Binance",
      logo: "./assets/logo-binance.png",
      logoAlt: "Logo Binance"
    });
  }
  return tabs;
}

function formatVeNumber(value, maxDecimals = 2) {
  return Number(value || 0).toLocaleString("es-VE", {
    minimumFractionDigits: 2,
    maximumFractionDigits: maxDecimals
  });
}

function formatShortTimestamp(ts) {
  if (!ts) return "";
  const raw = String(ts).trim();
  const parsed = new Date(raw);
  if (!Number.isNaN(parsed.getTime())) {
    return parsed.toLocaleString("es-VE", {
      day: "2-digit",
      month: "2-digit",
      hour: "2-digit",
      minute: "2-digit"
    });
  }
  return raw;
}

function calcBinanceComparison(payUsd) {
  const baseUsd = Number(payUsd || 0);
  const euro = Number(state.bcvEuroRate || 0);
  const binance = Number(state.binanceRate || 0);
  if (!(baseUsd > 0 && euro > 0 && binance > 0)) {
    return {
      hasComparison: false,
      baseUsd,
      euroBs: euro > 0 ? Number((baseUsd * euro).toFixed(2)) : 0,
      usdtPayable: Number(baseUsd.toFixed(2)),
      diffUsdt: 0,
      diffPct: 0,
      isSaving: false,
      isMoreExpensive: false
    };
  }
  const euroBs = Number((baseUsd * euro).toFixed(2));
  const usdtPayable = Number((euroBs / binance).toFixed(2));
  const diffUsdt = Number((baseUsd - usdtPayable).toFixed(2));
  const diffPct = Number((((baseUsd - usdtPayable) / baseUsd) * 100).toFixed(1));
  return {
    hasComparison: true,
    baseUsd,
    euroBs,
    usdtPayable,
    diffUsdt,
    diffPct,
    isSaving: diffUsdt > 0.004,
    isMoreExpensive: diffUsdt < -0.004
  };
}

const RATES_CACHE_KEY = "gm_rates_cache_v1";
const RATES_CACHE_TTL_MS = 10 * 60 * 1000;
const STORE_CACHE_PREFIX = "gm_store_cache_v1_";
const STORE_CACHE_TTL_MS = 5 * 60 * 1000;

function readJsonCacheEntry(key, maxAgeMs) {
  try {
    const raw = window.localStorage.getItem(key);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed !== "object" || !Number.isFinite(parsed.savedAt)) return null;
    if (maxAgeMs > 0 && Date.now() - parsed.savedAt > maxAgeMs) return null;
    if (!parsed.data) return null;
    return { savedAt: parsed.savedAt, data: parsed.data };
  } catch (_) {
    return null;
  }
}

function readJsonCache(key, maxAgeMs) {
  const entry = readJsonCacheEntry(key, maxAgeMs);
  return entry ? entry.data : null;
}

function writeJsonCache(key, data) {
  try {
    window.localStorage.setItem(key, JSON.stringify({ savedAt: Date.now(), data }));
  } catch (_) {
    // Ignorar si el almacenamiento local está lleno o restringido
  }
}

function removeJsonCache(key) {
  try {
    window.localStorage.removeItem(key);
  } catch (_) {
    // Ignorar si el almacenamiento local está restringido
  }
}

async function fetchLiveBcvEuroRate(manualRefresh = false, storeHint = null) {
  if (manualRefresh) {
    el.bcvRateLabel.textContent = "Consultando tasas actualizadas…";
  } else {
    const cachedEntry = readJsonCacheEntry(RATES_CACHE_KEY, RATES_CACHE_TTL_MS);
    const storeUpdatedMs = Number(storeHint && storeHint.storeUpdatedMs) || 0;
    const storeHasRate = Number(storeHint && storeHint.storeRate) > 0;
    const cacheIsFresherThanStore = cachedEntry && (!storeHasRate || cachedEntry.savedAt >= storeUpdatedMs);
    if (cacheIsFresherThanStore && Number(cachedEntry.data.euro) > 0) {
      const cachedRates = cachedEntry.data;
      state.bcvEuroRate = Number(cachedRates.euro);
      state.bcvEuroUpdated = String(cachedRates.euroUpdated || "");
      state.bcvEuroSource = String(cachedRates.source || "cache");
      if (Number(cachedRates.binance) > 0) {
        state.binanceRate = Number(cachedRates.binance);
        state.binanceUpdated = String(cachedRates.binanceUpdated || "");
      }
      if (Number(cachedRates.bcv) > 0) {
        state.bcvDolarRate = Number(cachedRates.bcv);
      }
      renderRateBar();
      renderDeliveryQuoteCard();
      renderCart();
      return;
    }
  }

  const prevRefreshText = el.refreshBcvBtn ? el.refreshBcvBtn.textContent : "";
  if (manualRefresh && el.refreshBcvBtn) {
    el.refreshBcvBtn.disabled = true;
    el.refreshBcvBtn.textContent = "Actualizando…";
  }

  try {
    // Fuente principal: TuRepo (devuelve Euro BCV, Binance P2P y Dólar BCV con CORS abierto)
    try {
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 6000);
      const res = await fetch("https://turepo.com/api/tasas", {
        signal: controller.signal,
        cache: "no-store"
      });
      clearTimeout(timer);
      if (res.ok) {
        const json = await res.json();
        const euroVal = Number(json && json.euro);
        const binanceVal = Number(json && json.binance);
        const bcvVal = Number(json && json.bcv);
        let updatedAny = false;
        if (Number.isFinite(euroVal) && euroVal > 0 && euroVal < 1000000000) {
          state.bcvEuroRate = euroVal;
          state.bcvEuroUpdated = formatShortTimestamp(json.euro_ts) || new Date().toLocaleDateString("es-VE");
          state.bcvEuroSource = "turepo";
          updatedAny = true;
        }
        if (Number.isFinite(binanceVal) && binanceVal > 0 && binanceVal < 1000000000) {
          state.binanceRate = binanceVal;
          state.binanceUpdated = formatShortTimestamp(json.binance_ts) || new Date().toLocaleDateString("es-VE");
          updatedAny = true;
        }
        if (Number.isFinite(bcvVal) && bcvVal > 0 && bcvVal < 1000000000) {
          state.bcvDolarRate = bcvVal;
        }
        if (updatedAny) {
          writeJsonCache(RATES_CACHE_KEY, {
            euro: state.bcvEuroRate,
            euroUpdated: state.bcvEuroUpdated,
            binance: state.binanceRate,
            binanceUpdated: state.binanceUpdated,
            bcv: state.bcvDolarRate,
            source: state.bcvEuroSource
          });
          renderRateBar();
          renderDeliveryQuoteCard();
          renderCart();
          return;
        }
      }
    } catch (_) {
      // Respaldo automático si turepo.com no responde temporalmente
    }

    const fallbackEndpoints = [
      { url: "https://pydolarve.org/api/v1/euro?page=bcv", label: "pydolarve" },
      { url: "https://ve.dolarapi.com/v1/euros/oficial", label: "dolarapi" },
      { url: "https://ve.dolarapi.com/v1/euros/oficial/ultimo", label: "dolarapi" }
    ];
    for (const ep of fallbackEndpoints) {
      try {
        const controller = new AbortController();
        const timer = setTimeout(() => controller.abort(), 5000);
        const res = await fetch(ep.url, { signal: controller.signal, cache: "no-store" });
        clearTimeout(timer);
        if (!res.ok) continue;
        const json = await res.json();
        const rawCandidates = [
          json && json.price,
          json && json.data && json.data.price,
          json && json.monitors && json.monitors.bcv && json.monitors.bcv.price,
          json && json.promedio,
          json && json.venta,
          json && json.compra
        ];
        const validRate = rawCandidates
          .map((v) => Number(typeof v === "string" ? v.replace(",", ".") : v))
          .find((v) => Number.isFinite(v) && v > 0 && v < 1000000000);
        if (validRate) {
          state.bcvEuroRate = validRate;
          state.bcvEuroUpdated =
            formatShortTimestamp(json && (json.last_update || json.fechaActualizacion)) ||
            new Date().toLocaleDateString("es-VE");
          state.bcvEuroSource = ep.label;
          writeJsonCache(RATES_CACHE_KEY, {
            euro: state.bcvEuroRate,
            euroUpdated: state.bcvEuroUpdated,
            binance: state.binanceRate,
            binanceUpdated: state.binanceUpdated,
            bcv: state.bcvDolarRate,
            source: state.bcvEuroSource
          });
          renderRateBar();
          renderDeliveryQuoteCard();
          renderCart();
          return;
        }
      } catch (_) {
        // Continuar al siguiente respaldo o usar la tasa guardada por el taller
      }
    }
    renderRateBar();
    renderDeliveryQuoteCard();
    renderCart();
  } finally {
    if (manualRefresh && el.refreshBcvBtn) {
      el.refreshBcvBtn.disabled = false;
      el.refreshBcvBtn.textContent = prevRefreshText || "Actualizar";
    }
  }
}

function renderRateBar() {
  if (state.bcvEuroRate > 0) {
    const euroTxt = `Euro BCV: Bs. ${formatVeNumber(state.bcvEuroRate, 2)}`;
    const binanceTxt = state.binanceRate > 0
      ? ` • Binance: Bs. ${formatVeNumber(state.binanceRate, 2)}`
      : "";
    el.bcvRateLabel.textContent = `${euroTxt}${binanceTxt}`;
    const updatedTxt = state.bcvEuroUpdated ? `Actualizada: ${state.bcvEuroUpdated}` : "Tasas vigentes";
    el.bcvRateSub.textContent = state.binanceRate > 0
      ? `${updatedTxt} • Comparamos Bs. vs USDT al pagar`
      : updatedTxt;
  } else {
    el.bcvRateLabel.textContent = "Tasa Euro BCV no disponible";
    el.bcvRateSub.textContent = "Toca Actualizar para consultar o elige Binance / Pagar luego";
  }
}

function copyTextWithFeedback(btn, text) {
  if (!text) return;
  const done = () => {
    const orig = btn.textContent;
    btn.textContent = "✓ Copiado";
    setTimeout(() => {
      btn.textContent = orig;
    }, 1200);
  };
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text).then(done).catch(() => {});
  }
}

function addCredRow(container, label, value, copyValue = value) {
  if (!value) return;
  const row = document.createElement("div");
  row.className = "cred-row";
  const left = document.createElement("div");
  const lbl = document.createElement("span");
  lbl.className = "cred-label";
  lbl.textContent = label;
  const val = document.createElement("span");
  val.className = "cred-value";
  val.textContent = value;
  left.append(lbl, val);

  const copyBtn = document.createElement("button");
  copyBtn.type = "button";
  copyBtn.className = "mini-btn";
  copyBtn.textContent = "Copiar";
  copyBtn.addEventListener("click", () => copyTextWithFeedback(copyBtn, copyValue));
  row.append(left, copyBtn);
  container.appendChild(row);
}

function buildSelectedAccountSummary(payUsdForBinance = 0) {
  if (state.paymentMethod === "pago_movil") {
    const acc = state.paymentMethods.pagosMoviles[state.selectedAccountIndex];
    return acc ? `${acc.banco} • ${acc.telefono}` : "Pago Móvil";
  }
  if (state.paymentMethod === "banco_nacional") {
    const acc = state.paymentMethods.cuentasNacionales[state.selectedAccountIndex];
    return acc ? `${acc.banco} • ${acc.numeroCuenta}` : "Banco Nacional";
  }
  if (state.paymentMethod === "binance") {
    const b = state.paymentMethods.binance;
    const base = !b ? "Binance" : (b.payId ? `Pay ID ${b.payId}` : (b.email || b.telefono || "Binance"));
    if (payUsdForBinance > 0) {
      const cmp = calcBinanceComparison(payUsdForBinance);
      if (cmp.hasComparison) {
        return `${base} • ${cmp.usdtPayable.toFixed(2)} USDT (ref. Euro BCV)`;
      }
    }
    return base;
  }
  return "";
}

function renderPaymentSection(totalAmount) {
  const modeButtons = el.paymentModeGroup.querySelectorAll("button[data-pay-mode]");
  modeButtons.forEach((btn) => {
    const active = btn.dataset.payMode === state.paymentMode;
    btn.classList.toggle("active", active);
    btn.setAttribute("aria-checked", active ? "true" : "false");
  });

  el.fabricacionNotice.classList.toggle("hidden", state.paymentMode !== "pago_completo");
  el.abonoPanel.classList.toggle("hidden", state.paymentMode !== "abono");

  const half = Number((totalAmount * 0.5).toFixed(2));
  const thirty = Number((totalAmount * 0.3).toFixed(2));
  el.abonoPreset50.textContent = `50% (${formatMoney(half)})`;
  el.abonoPreset30.textContent = `30% (${formatMoney(thirty)})`;

  const payUsd = getPayableUsd(totalAmount);
  const binanceCmp = calcBinanceComparison(payUsd);
  if (state.paymentMode === "abono") {
    const bsHint = formatBs(payUsd);
    if (payUsd > 0) {
      const parts = [];
      if (bsHint) parts.push(`Euro BCV: ${bsHint}`);
      else parts.push(`Monto: ${formatMoney(payUsd)}`);
      if (state.paymentMethods.binance && binanceCmp.hasComparison) {
        parts.push(`En Binance: ${binanceCmp.usdtPayable.toFixed(2)} USDT`);
      }
      el.abonoBsHint.textContent = `Equivalente — ${parts.join(" • ")}`;
      if (payUsd >= totalAmount && totalAmount > 0) {
        showFieldError(
          el.abonoUsdInput,
          el.errAbonoInput,
          `Tu abono (${formatMoney(payUsd)}) es igual o mayor al total (${formatMoney(totalAmount)}). Cámbialo o elige «Pago completo».`
        );
      } else {
        clearFieldError(el.abonoUsdInput, el.errAbonoInput);
      }
    } else {
      el.abonoBsHint.textContent = "Ingresa un monto mayor a €0.00 y menor al total";
    }
  } else {
    clearFieldError(el.abonoUsdInput, el.errAbonoInput);
  }

  if (el.deliveryAddedNotice) {
    const showDeliveryNotice =
      state.paymentMode === "pago_completo" &&
      state.deliveryMethod === "delivery" &&
      getDeliveryFeeUsd() > 0 &&
      state.lastPaymentModeTotalAtDeliveryAlert > 0;
    if (showDeliveryNotice) {
      el.deliveryAddedNotice.textContent =
        `Se incluyó el costo de Delivery (${formatMoney(getDeliveryFeeUsd())}). Nuevo total a pagar: ${formatMoney(totalAmount)}.`;
      el.deliveryAddedNotice.classList.remove("hidden");
    } else {
      el.deliveryAddedNotice.classList.add("hidden");
    }
  }

  const needsPaymentDetails = state.paymentMode === "pago_completo" || state.paymentMode === "abono";
  el.paymentDetailsPanel.classList.toggle("hidden", !needsPaymentDetails);
  if (!needsPaymentDetails) {
    el.binanceSavingsHint.classList.add("hidden");
    return;
  }

  const tabs = getAvailablePaymentTabs();
  el.paymentMethodTabs.replaceChildren();
  el.paymentAccountChips.replaceChildren();
  el.paymentAccountCard.replaceChildren();

  if (tabs.length === 0) {
    el.paymentNoMethods.classList.remove("hidden");
    el.paymentAccountCard.classList.add("hidden");
    el.binanceSavingsHint.classList.add("hidden");
    state.paymentMethod = "";
    return;
  }

  el.paymentNoMethods.classList.add("hidden");
  el.paymentAccountCard.classList.remove("hidden");

  if (!tabs.some((t) => t.id === state.paymentMethod)) {
    state.paymentMethod = tabs[0].id;
    state.selectedAccountIndex = 0;
  }

  const hasBinanceTab = tabs.some((t) => t.id === "binance");
  if (hasBinanceTab && binanceCmp.hasComparison && binanceCmp.isSaving) {
    const pctTxt = binanceCmp.diffPct.toFixed(1).replace(".", ",");
    el.binanceSavingsHint.textContent =
      `💡 Pagando por Binance hoy ahorras ${binanceCmp.diffUsdt.toFixed(2)} USDT (-${pctTxt}% frente a ${formatMoney(payUsd)}). Toca Binance para ver el cálculo.`;
    el.binanceSavingsHint.classList.remove("hidden");
  } else {
    el.binanceSavingsHint.classList.add("hidden");
  }

  for (const tab of tabs) {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = tab.id === state.paymentMethod ? "pay-tab active" : "pay-tab";
    btn.setAttribute("aria-label", tab.label);
    if (tab.logo) {
      const logoBox = document.createElement("span");
      logoBox.className = "pay-tab-logo-box";
      const logoImg = document.createElement("img");
      logoImg.className = "pay-tab-logo";
      logoImg.src = tab.logo;
      logoImg.alt = tab.logoAlt || tab.label;
      logoImg.loading = "lazy";
      logoBox.appendChild(logoImg);
      btn.appendChild(logoBox);
    } else {
      btn.textContent = tab.label;
    }
    btn.addEventListener("click", () => {
      state.paymentMethod = tab.id;
      state.selectedAccountIndex = 0;
      setFormError("");
      renderCart();
    });
    el.paymentMethodTabs.appendChild(btn);
  }

  if (state.paymentMethod === "binance") {
    el.payerSectionSub.textContent = "Indica desde qué cuenta Binance enviaste los USDT, pega el ID de orden y sube la captura del comprobante.";
    el.payerBankWrap.classList.add("hidden");
    el.payerBinanceWrap.classList.remove("hidden");
    el.paymentRefLabel.textContent = "ID de orden / transacción Binance *";
    el.paymentRefInput.placeholder = "Ej. últimos dígitos u Order ID de Binance Pay";
    el.paymentRefHint.textContent = "Copia el monto exacto en USDT y el correo o Pay ID de arriba. Luego pega el ID del comprobante aquí.";
  } else if (state.paymentMethod === "pago_movil") {
    el.payerSectionSub.textContent = "Completa los datos de tu Pago Móvil y adjunta la foto o captura para que el taller lo confirme rápido.";
    el.payerBankWrap.classList.remove("hidden");
    el.payerPhoneField.classList.remove("hidden");
    el.payerIdLabel.textContent = "Cédula / RIF del titular";
    el.payerIdInput.placeholder = "Ej. V-20111222";
    el.payerBinanceWrap.classList.add("hidden");
    el.paymentRefLabel.textContent = "Número de referencia de Pago Móvil *";
    el.paymentRefInput.placeholder = "Ej. últimos 6 dígitos de la referencia";
    el.paymentRefHint.textContent = "Al hacer el Pago Móvil, escribe los últimos 6 dígitos (o la referencia completa) para confirmar rápido.";
  } else {
    el.payerSectionSub.textContent = "Completa los datos de tu transferencia bancaria y adjunta la foto o captura del comprobante.";
    el.payerBankWrap.classList.remove("hidden");
    el.payerPhoneField.classList.add("hidden");
    el.payerIdLabel.textContent = "Nombre o cédula del titular de la cuenta";
    el.payerIdInput.placeholder = "Ej. María Pérez / V-20111222";
    el.payerBinanceWrap.classList.add("hidden");
    el.paymentRefLabel.textContent = "Número de referencia de transferencia *";
    el.paymentRefInput.placeholder = "Ej. número de comprobante bancario";
    el.paymentRefHint.textContent = "Escribe el número de referencia de la transferencia para que el taller la verifique.";
  }

  const amtBox = document.createElement("div");
  amtBox.className = (state.paymentMethod === "binance" && binanceCmp.hasComparison && binanceCmp.isSaving)
    ? "amount-highlight savings"
    : "amount-highlight";
  const amtLeft = document.createElement("div");
  const amtSub = document.createElement("span");
  amtSub.className = "cred-label";
  const amtStrong = document.createElement("strong");

  let copyAmountStr = "";
  if (state.paymentMethod === "binance") {
    amtSub.textContent = "Monto a enviar en Binance";
    if (binanceCmp.hasComparison) {
      amtStrong.textContent = `${binanceCmp.usdtPayable.toFixed(2)} USDT`;
      copyAmountStr = binanceCmp.usdtPayable.toFixed(2);
      amtLeft.append(amtSub, amtStrong);
      if (binanceCmp.isSaving) {
        const savingSub = document.createElement("span");
        savingSub.className = "amount-savings-sub";
        savingSub.textContent = `En vez de ${payUsd.toFixed(2)} USDT — ahorras ${binanceCmp.diffUsdt.toFixed(2)} USDT`;
        amtLeft.appendChild(savingSub);
      }
    } else {
      amtStrong.textContent = `${payUsd.toFixed(2)} USDT`;
      copyAmountStr = payUsd.toFixed(2);
      amtLeft.append(amtSub, amtStrong);
    }
  } else {
    const bsNumeric = calcBsNumeric(payUsd);
    amtSub.textContent = state.bcvEuroRate > 0
      ? `Total en Bolívares (Euro BCV: Bs. ${formatVeNumber(state.bcvEuroRate, 2)})`
      : "Total equivalente (tasa BCV pendiente)";
    amtStrong.textContent = bsNumeric > 0
      ? `Bs. ${formatVeNumber(bsNumeric, 2)}`
      : `${formatMoney(payUsd)}`;
    copyAmountStr = bsNumeric > 0 ? bsNumeric.toFixed(2) : payUsd.toFixed(2);
    amtLeft.append(amtSub, amtStrong);
  }
  const copyAmtBtn = document.createElement("button");
  copyAmtBtn.type = "button";
  copyAmtBtn.className = "mini-btn";
  copyAmtBtn.textContent = "Copiar monto";
  copyAmtBtn.addEventListener("click", () => copyTextWithFeedback(copyAmtBtn, copyAmountStr));
  amtBox.append(amtLeft, copyAmtBtn);
  el.paymentAccountCard.appendChild(amtBox);

  if (state.paymentMethod === "pago_movil") {
    const list = state.paymentMethods.pagosMoviles;
    if (state.selectedAccountIndex >= list.length) state.selectedAccountIndex = 0;
    if (list.length > 1) {
      list.forEach((acc, idx) => {
        const chip = document.createElement("button");
        chip.type = "button";
        chip.className = idx === state.selectedAccountIndex ? "phone-chip active" : "phone-chip";
        chip.textContent = acc.banco;
        chip.addEventListener("click", () => {
          state.selectedAccountIndex = idx;
          renderPaymentSection(getCartTotalUsd());
        });
        el.paymentAccountChips.appendChild(chip);
      });
    }
    const acc = list[state.selectedAccountIndex];
    if (acc) {
      addCredRow(el.paymentAccountCard, "Banco", acc.banco);
      addCredRow(el.paymentAccountCard, "Titular / Razón Social", acc.titular);
      addCredRow(el.paymentAccountCard, "CI / RIF", acc.ciRif);
      addCredRow(el.paymentAccountCard, "Teléfono Pago Móvil", acc.telefono);
    }
  } else if (state.paymentMethod === "banco_nacional") {
    const list = state.paymentMethods.cuentasNacionales;
    if (state.selectedAccountIndex >= list.length) state.selectedAccountIndex = 0;
    if (list.length > 1) {
      list.forEach((acc, idx) => {
        const chip = document.createElement("button");
        chip.type = "button";
        chip.className = idx === state.selectedAccountIndex ? "phone-chip active" : "phone-chip";
        chip.textContent = acc.banco;
        chip.addEventListener("click", () => {
          state.selectedAccountIndex = idx;
          renderPaymentSection(getCartTotalUsd());
        });
        el.paymentAccountChips.appendChild(chip);
      });
    }
    const acc = list[state.selectedAccountIndex];
    if (acc) {
      addCredRow(el.paymentAccountCard, "Banco", acc.banco);
      addCredRow(el.paymentAccountCard, "Titular / Razón Social", acc.titular);
      addCredRow(el.paymentAccountCard, "CI / RIF", acc.ciRif);
      addCredRow(el.paymentAccountCard, "Número de cuenta", acc.numeroCuenta);
    }
  } else if (state.paymentMethod === "binance") {
    if (binanceCmp.hasComparison) {
      const cmpBox = document.createElement("div");
      cmpBox.className = "binance-compare-box";

      const cmpTitle = document.createElement("div");
      cmpTitle.className = "compare-title";
      cmpTitle.textContent = "💡 Comparación de tasas hoy";
      cmpBox.appendChild(cmpTitle);

      const rowBs = document.createElement("div");
      rowBs.className = "compare-row";
      const rowBsLeft = document.createElement("div");
      const rowBsLbl = document.createElement("span");
      rowBsLbl.className = "compare-label";
      rowBsLbl.textContent = "Pago en Bs. (Euro BCV)";
      const rowBsSub = document.createElement("span");
      rowBsSub.className = "compare-sub";
      rowBsSub.textContent = `Tasa Bs. ${formatVeNumber(state.bcvEuroRate, 2)} / €`;
      rowBsLeft.append(rowBsLbl, rowBsSub);
      const rowBsVal = document.createElement("span");
      rowBsVal.className = "compare-val";
      rowBsVal.textContent = `Bs. ${formatVeNumber(binanceCmp.euroBs, 2)}`;
      rowBs.append(rowBsLeft, rowBsVal);
      cmpBox.appendChild(rowBs);

      const rowUsdt = document.createElement("div");
      rowUsdt.className = "compare-row";
      const rowUsdtLeft = document.createElement("div");
      const rowUsdtLbl = document.createElement("span");
      rowUsdtLbl.className = "compare-label";
      rowUsdtLbl.textContent = "Pago en Binance (USDT)";
      const rowUsdtSub = document.createElement("span");
      rowUsdtSub.className = "compare-sub";
      rowUsdtSub.textContent = `Tasa Bs. ${formatVeNumber(state.binanceRate, 2)} / USDT`;
      rowUsdtLeft.append(rowUsdtLbl, rowUsdtSub);
      const rowUsdtVal = document.createElement("span");
      rowUsdtVal.className = "compare-val";
      rowUsdtVal.textContent = `${binanceCmp.usdtPayable.toFixed(2)} USDT`;
      rowUsdt.append(rowUsdtLeft, rowUsdtVal);
      cmpBox.appendChild(rowUsdt);

      const banner = document.createElement("div");
      if (binanceCmp.isSaving) {
        banner.className = "compare-banner ok";
        const pctTxt = binanceCmp.diffPct.toFixed(1).replace(".", ",");
        banner.textContent = `✅ Ahorro por pagar en Binance: ${binanceCmp.diffUsdt.toFixed(2)} USDT menos (-${pctTxt}% sobre ${formatMoney(payUsd)})`;
      } else if (binanceCmp.isMoreExpensive) {
        banner.className = "compare-banner neutral";
        const extraUsdt = Math.abs(binanceCmp.diffUsdt).toFixed(2);
        banner.textContent = `ℹ️ Hoy la tasa Binance está por debajo del Euro BCV (+${extraUsdt} USDT equiv.). También puedes pagar en Bs. a Euro BCV.`;
      } else {
        banner.className = "compare-banner neutral";
        banner.textContent = "ℹ️ Hoy ambas tasas están equivalentes.";
      }
      cmpBox.appendChild(banner);
      el.paymentAccountCard.appendChild(cmpBox);
    }

    const bHeader = document.createElement("div");
    bHeader.className = "binance-card-header";
    const bLogo = document.createElement("img");
    bLogo.src = "./assets/logo-binance.png";
    bLogo.alt = "Logo Binance";
    bLogo.loading = "lazy";
    bHeader.appendChild(bLogo);
    el.paymentAccountCard.prepend(bHeader);

    const b = state.paymentMethods.binance;
  if (b) {
      addCredRow(el.paymentAccountCard, "Correo Binance", b.email);
      addCredRow(el.paymentAccountCard, "Teléfono Binance", b.telefono);
      addCredRow(el.paymentAccountCard, "Binance Pay ID", b.payId);
    }
  }
  updateSubmitButtonLabel(totalAmount);
}

function setPaymentMode(mode) {
  state.paymentMode = ["pago_completo", "abono", "pagar_luego"].includes(mode)
    ? mode
    : "pagar_luego";
  if (state.paymentMode === "abono" && !state.abonoUsdInput) {
    const total = getCartTotalUsd();
    if (total > 0) {
      const half = Number((total * 0.5).toFixed(2));
      state.abonoUsdInput = String(half);
      el.abonoUsdInput.value = state.abonoUsdInput;
    }
  }
  state.lastPaymentModeTotalAtDeliveryAlert = 0;
  clearFieldError(el.abonoUsdInput, el.errAbonoInput);
  clearFieldError(el.paymentRefInput, el.errPaymentRef);
  setFormError("");
  renderPaymentSection(getCartTotalUsd());
  renderStep4SummaryPill(getCartTotalUsd());
  updateSubmitButtonLabel(getCartTotalUsd());
}

function setupPaymentSelector() {
  const buttons = el.paymentModeGroup.querySelectorAll("button[data-pay-mode]");
  buttons.forEach((btn) => {
    btn.addEventListener("click", () => {
      setPaymentMode(btn.dataset.payMode);
      scheduleSaveDraft();
    });
  });

  el.abonoPreset50.addEventListener("click", () => {
    const val = Number((getCartTotalUsd() * 0.5).toFixed(2));
    state.abonoUsdInput = val > 0 ? String(val) : "";
    el.abonoUsdInput.value = state.abonoUsdInput;
    clearFieldError(el.abonoUsdInput, el.errAbonoInput);
    renderPaymentSection(getCartTotalUsd());
    renderStep4SummaryPill(getCartTotalUsd());
    scheduleSaveDraft();
  });

  el.abonoPreset30.addEventListener("click", () => {
    const val = Number((getCartTotalUsd() * 0.3).toFixed(2));
    state.abonoUsdInput = val > 0 ? String(val) : "";
    el.abonoUsdInput.value = state.abonoUsdInput;
    clearFieldError(el.abonoUsdInput, el.errAbonoInput);
    renderPaymentSection(getCartTotalUsd());
    renderStep4SummaryPill(getCartTotalUsd());
    scheduleSaveDraft();
  });

  el.abonoUsdInput.addEventListener("input", (e) => {
    state.abonoUsdInput = e.target.value;
    clearFieldError(el.abonoUsdInput, el.errAbonoInput);
    setFormError("");
    renderPaymentSection(getCartTotalUsd());
    renderStep4SummaryPill(getCartTotalUsd());
    scheduleSaveDraft();
  });

  el.refreshBcvBtn.addEventListener("click", () => {
    fetchLiveBcvEuroRate(true);
  });

  el.paymentProofInput.addEventListener("change", (evt) => {
    const file = evt.target.files && evt.target.files[0];
    if (file) {
      handlePaymentProofFileSelected(file);
    }
  });

  el.removeProofBtn.addEventListener("click", () => {
    clearPaymentProof();
  });
}

const MAX_PROOF_DATA_URL_CHARS = 340000;
const SAFE_PROOF_DATA_URL_REGEX = /^data:image\/(jpeg|png|webp);base64,[A-Za-z0-9+/=]+$/i;

function setProofError(msg) {
  if (!msg) {
    el.proofErrorText.classList.add("hidden");
    el.proofErrorText.textContent = "";
  } else {
    el.proofErrorText.textContent = msg;
    el.proofErrorText.classList.remove("hidden");
  }
}

function clearPaymentProof() {
  state.comprobanteDataUrl = "";
  state.comprobanteSizeKb = 0;
  el.paymentProofInput.value = "";
  el.paymentProofPreview.src = "";
  el.proofPreviewWrap.classList.add("hidden");
  el.paymentProofTrigger.classList.remove("hidden");
  el.proofUploadHelper.classList.remove("hidden");
  el.proofUploadBox.classList.remove("has-file");
  setProofError("");
}

function compressPaymentProofImage(file) {
  return new Promise((resolve, reject) => {
    if (!file || !file.type || !file.type.startsWith("image/")) {
      reject(new Error("Selecciona un archivo de imagen válido (JPG, PNG o WebP)."));
      return;
    }
    if (file.size > 15 * 1024 * 1024) {
      reject(new Error("La imagen es demasiado grande (máximo 15 MB antes de comprimir)."));
      return;
    }
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("No se pudo leer la foto seleccionada."));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error("No se pudo procesar la imagen. Prueba con otra foto o captura."));
      img.onload = () => {
        const attempts = [
          { maxDim: 960, quality: 0.76 },
          { maxDim: 800, quality: 0.66 },
          { maxDim: 680, quality: 0.56 },
          { maxDim: 560, quality: 0.48 }
        ];
        for (const { maxDim, quality } of attempts) {
          const scale = Math.min(1, maxDim / Math.max(img.naturalWidth || 1, img.naturalHeight || 1));
          const w = Math.max(1, Math.round((img.naturalWidth || 1) * scale));
          const h = Math.max(1, Math.round((img.naturalHeight || 1) * scale));
          const canvas = document.createElement("canvas");
          canvas.width = w;
          canvas.height = h;
          const ctx = canvas.getContext("2d");
          if (!ctx) continue;
          ctx.fillStyle = "#FFFFFF";
          ctx.fillRect(0, 0, w, h);
          ctx.drawImage(img, 0, 0, w, h);
          const dataUrl = canvas.toDataURL("image/jpeg", quality);
          if (dataUrl && dataUrl.length <= MAX_PROOF_DATA_URL_CHARS && SAFE_PROOF_DATA_URL_REGEX.test(dataUrl)) {
            const approxKb = Math.max(1, Math.round((dataUrl.length * 0.75) / 1024));
            resolve({ dataUrl, approxKb });
            return;
          }
        }
        reject(new Error("No se pudo reducir lo suficiente la imagen. Intenta recortar la captura."));
      };
      img.src = String(reader.result || "");
    };
    reader.readAsDataURL(file);
  });
}

async function handlePaymentProofFileSelected(file) {
  setProofError("");
  el.paymentProofTrigger.textContent = "Procesando foto…";
  try {
    const { dataUrl, approxKb } = await compressPaymentProofImage(file);
    state.comprobanteDataUrl = dataUrl;
    state.comprobanteSizeKb = approxKb;
    el.paymentProofPreview.src = dataUrl;
    el.proofStatusText.textContent = `✓ Comprobante listo (${approxKb} KB)`;
    el.paymentProofTrigger.classList.add("hidden");
    el.proofUploadHelper.classList.add("hidden");
    el.proofPreviewWrap.classList.remove("hidden");
    el.proofUploadBox.classList.add("has-file");
  } catch (err) {
    clearPaymentProof();
    setProofError((err && err.message) || "No se pudo cargar la foto del comprobante.");
  } finally {
    el.paymentProofTrigger.textContent = "📷 Subir foto del comprobante";
  }
}

function buildPayerDataSummary(metodoPago) {
  const parts = [];
  if (metodoPago === "binance") {
    const acc = el.payerBinanceInput.value.trim().slice(0, 100);
    if (acc) parts.push(`Binance: ${acc}`);
  } else if (metodoPago === "pago_movil") {
    const banco = el.payerBankInput.value.trim().slice(0, 60);
    const tel = el.payerPhoneInput.value.trim().slice(0, 30);
    const ci = el.payerIdInput.value.trim().slice(0, 60);
    if (banco) parts.push(`Banco: ${banco}`);
    if (tel) parts.push(`Tel: ${tel}`);
    if (ci) parts.push(`CI/RIF: ${ci}`);
  } else if (metodoPago === "banco_nacional") {
    const banco = el.payerBankInput.value.trim().slice(0, 60);
    const titular = el.payerIdInput.value.trim().slice(0, 60);
    if (banco) parts.push(`Banco: ${banco}`);
    if (titular) parts.push(`Titular: ${titular}`);
  }
  return parts.join(" • ").slice(0, 220);
}

function setDeliveryMethod(method) {
  state.deliveryMethod = ["retiro", "delivery", "envio_nacional"].includes(method)
    ? method
    : "retiro";
  const buttons = el.deliveryGroup.querySelectorAll("button[data-delivery]");
  buttons.forEach((btn) => {
    const active = btn.dataset.delivery === state.deliveryMethod;
    btn.classList.toggle("active", active);
    btn.setAttribute("aria-checked", active ? "true" : "false");
  });

  el.deliveryPanel.classList.toggle("hidden", state.deliveryMethod !== "delivery");
  el.envioPanel.classList.toggle("hidden", state.deliveryMethod !== "envio_nacional");

  if (state.deliveryMethod === "delivery") {
    el.clientNotes.placeholder = "Punto de referencia adicional, color o talla";
    ensureDeliveryMapInitialized();
    renderDeliveryQuoteCard();
  } else if (state.deliveryMethod === "envio_nacional") {
    el.clientNotes.placeholder = "Color, talla o indicación adicional";
  } else {
    el.clientNotes.placeholder = "Hora aproximada de retiro, color o talla";
  }

  setFormError("");
  renderCart();
}

function setupDeliverySelector() {
  const buttons = el.deliveryGroup.querySelectorAll("button[data-delivery]");
  buttons.forEach((btn) => {
    btn.addEventListener("click", () => {
      setDeliveryMethod(btn.dataset.delivery);
      clearFieldError(null, el.errDelivery);
      clearFieldError(el.deliveryManualAddress, el.errDeliveryManual);
      scheduleSaveDraft();
    });
  });
  el.deliveryGpsBtn.addEventListener("click", requestCustomerBrowserGps);
  el.deliverySearchBtn.addEventListener("click", () => {
    searchDeliveryAddress(true);
  });
  el.deliveryAddressInput.addEventListener("keydown", (evt) => {
    if (evt.key === "Enter") {
      evt.preventDefault();
      searchDeliveryAddress(true);
    }
  });
  el.deliveryAddressInput.addEventListener("input", () => {
    if (searchDebounceTimer) clearTimeout(searchDebounceTimer);
    const val = el.deliveryAddressInput.value.trim();
    if (val.length < 3) {
      hideDeliverySearchResults();
      return;
    }
    searchDebounceTimer = setTimeout(() => {
      searchDeliveryAddress(false);
    }, 500);
  });
  if (el.deliveryRefInput) {
    el.deliveryRefInput.addEventListener("input", (e) => {
      state.deliveryRef = e.target.value;
      scheduleSaveDraft();
    });
  }
  setDeliveryMethod(state.deliveryMethod);
}

function renderSummaryInto(container, selected, total, extra = {}) {
  container.replaceChildren();
  const isEditable = Boolean(extra.editable);

  for (const item of selected) {
    const { product, qty, line } = item;
    const unitPrice = item.unitPrice !== undefined
      ? item.unitPrice
      : (line ? getLineUnitPrice(line, product) : getEffectiveUnitPrice(product));
    const variantParts = item.variantParts !== undefined
      ? item.variantParts
      : (line ? formatLineVariantParts(line, product) : formatItemVariantParts(product));
    const hasGenderInVariant = variantParts.some((vp) => ALL_GENDERS.includes(vp));
    const baseParts = [];
    if (product.genero && !isMultiGenderLabel(product.genero) && !hasGenderInVariant) {
      baseParts.push(product.genero);
    }
    const metaParts = [...baseParts, ...variantParts];

    if (isEditable && line) {
      const missing = getMissingOptionsForLine(line, product);
      const colorObj = getLineColorObj(line, product);
      const row = document.createElement("div");
      row.className = missing.length > 0 ? "cart-item-row missing-options" : "cart-item-row";

      const top = document.createElement("div");
      top.className = "cart-item-top";

      const info = document.createElement("div");
      info.className = "cart-item-info";

      const title = document.createElement("div");
      title.className = "cart-item-title";
      title.textContent = product.nombre;
      info.appendChild(title);

      if (metaParts.length > 0 || colorObj) {
        const variantEl = document.createElement("div");
        variantEl.className = "cart-item-variant";
        if (colorObj && colorObj.hex) {
          const dot = document.createElement("span");
          dot.className = "cart-item-color-dot";
          dot.style.backgroundColor = colorObj.hex;
          variantEl.appendChild(dot);
        }
        const metaText = document.createElement("span");
        metaText.textContent = metaParts.join(" • ");
        variantEl.appendChild(metaText);
        info.appendChild(variantEl);
      }

      if (missing.length > 0) {
        const missTag = document.createElement("span");
        missTag.className = "cart-item-missing-tag";
        missTag.textContent = formatMissingOptionsLabel(missing, product);
        info.appendChild(missTag);
      }

      const price = document.createElement("div");
      price.className = "cart-item-price";
      price.textContent = formatMoney(qty * unitPrice);

      top.append(info, price);

      const controls = document.createElement("div");
      controls.className = "cart-item-controls";

      const stepper = document.createElement("div");
      stepper.className = "cart-mini-stepper";

      const minusBtn = document.createElement("button");
      minusBtn.type = "button";
      minusBtn.setAttribute("aria-label", `Quitar uno de ${product.nombre}`);
      minusBtn.textContent = "−";
      minusBtn.addEventListener("click", () => updateLineQty(line.key, -1));

      const qtySpan = document.createElement("span");
      qtySpan.textContent = String(qty);

      const plusBtn = document.createElement("button");
      plusBtn.type = "button";
      plusBtn.setAttribute("aria-label", `Agregar uno de ${product.nombre}`);
      plusBtn.textContent = "+";
      plusBtn.addEventListener("click", () => updateLineQty(line.key, 1));

      stepper.append(minusBtn, qtySpan, plusBtn);

      const actions = document.createElement("div");
      actions.className = "cart-item-action-links";

      const editBtn = document.createElement("button");
      editBtn.type = "button";
      editBtn.className = "cart-edit-btn";
      editBtn.textContent = "Editar";
      editBtn.addEventListener("click", () => {
        state.activeEditKey.set(product.localId, line.key);
        if (state.search) {
          state.search = "";
          el.searchInput.value = "";
          renderCatalog();
        } else {
          updateProductCardDom(product.localId);
        }
        const card = el.catalogGrid.querySelector(`.product-card[data-local-id="${product.localId}"]`);
        if (card) card.scrollIntoView({ behavior: "smooth", block: "center" });
      });

      const removeBtn = document.createElement("button");
      removeBtn.type = "button";
      removeBtn.className = "cart-remove-btn";
      removeBtn.textContent = "Quitar";
      removeBtn.addEventListener("click", () => removeLineByKey(line.key));

      actions.append(editBtn, removeBtn);
      controls.append(stepper, actions);

      row.append(top, controls);
      container.appendChild(row);
    } else {
      const row = document.createElement("div");
      row.className = "summary-row";
      const left = document.createElement("span");
      const label = metaParts.length > 0
        ? `${product.nombre} (${metaParts.join(" • ")})`
        : product.nombre;
      left.textContent = `${qty} × ${label}`;
      const right = document.createElement("strong");
      right.textContent = formatMoney(qty * unitPrice);
      row.append(left, right);
      container.appendChild(row);
    }
  }

  const activeDeliveryMethod = extra.deliveryMethod || state.deliveryMethod;
  const activeEnvioEmpresa = extra.envioEmpresa !== undefined ? extra.envioEmpresa : state.envioEmpresa;
  const activeDeliveryFee = extra.deliveryCostoUsd !== undefined
    ? extra.deliveryCostoUsd
    : getDeliveryFeeUsd();

  if (activeDeliveryMethod === "delivery" && activeDeliveryFee > 0) {
    const feeRow = document.createElement("div");
    feeRow.className = "summary-row";
    const left = document.createElement("span");
    left.textContent = "Servicio Delivery";
    const right = document.createElement("strong");
    right.textContent = formatMoney(activeDeliveryFee);
    feeRow.append(left, right);
    container.appendChild(feeRow);
  }

  if (extra.deliveryMethod) {
    const deliveryRow = document.createElement("div");
    deliveryRow.className = "summary-row";
    const left = document.createElement("span");
    left.textContent = "Método de entrega";
    const right = document.createElement("strong");
    right.textContent = formatDeliveryLabel(extra.deliveryMethod, activeEnvioEmpresa);
    deliveryRow.append(left, right);
    container.appendChild(deliveryRow);
  }

  if (extra.deliveryDireccion) {
    const addrRow = document.createElement("div");
    addrRow.className = "summary-row";
    const left = document.createElement("span");
    left.textContent = "Dirección Delivery";
    const right = document.createElement("strong");
    right.textContent = extra.deliveryDireccion;
    addrRow.append(left, right);
    container.appendChild(addrRow);
  }

  if (extra.envioOficina) {
    const ofiRow = document.createElement("div");
    ofiRow.className = "summary-row";
    const left = document.createElement("span");
    left.textContent = "Oficina de envío";
    const right = document.createElement("strong");
    right.textContent = extra.envioOficina;
    ofiRow.append(left, right);
    container.appendChild(ofiRow);
  }

  if (extra.paymentInfo && extra.paymentInfo.modalidadPago) {
    const payRow = document.createElement("div");
    payRow.className = "summary-row";
    const left = document.createElement("span");
    left.textContent = "Pago";
    const right = document.createElement("strong");
    right.textContent = formatPaymentModeLabel(extra.paymentInfo.modalidadPago);
    payRow.append(left, right);
    container.appendChild(payRow);

    if (extra.paymentInfo.metodoPago) {
      const methodRow = document.createElement("div");
      methodRow.className = "summary-row";
      const mLeft = document.createElement("span");
      mLeft.textContent = "Canal / Referencia";
      const mRight = document.createElement("strong");
      const ch = formatPaymentChannelLabel(extra.paymentInfo.metodoPago);
      mRight.textContent = extra.paymentInfo.referenciaPago
        ? `${ch} • Ref: ${extra.paymentInfo.referenciaPago}`
        : ch;
      methodRow.append(mLeft, mRight);
      container.appendChild(methodRow);
    }

    if (extra.paymentInfo.montoPagadoUsd > 0) {
      const paidRow = document.createElement("div");
      paidRow.className = "summary-row";
      const pLeft = document.createElement("span");
      pLeft.textContent = "Monto reportado";
      const pRight = document.createElement("strong");
      if (extra.paymentInfo.binanceUsdt > 0) {
        const bsEq = extra.paymentInfo.euroBs > 0
          ? ` / Bs. ${formatVeNumber(extra.paymentInfo.euroBs, 2)}`
          : "";
        pRight.textContent = `${extra.paymentInfo.binanceUsdt.toFixed(2)} USDT (equiv. ${formatMoney(extra.paymentInfo.montoPagadoUsd)}${bsEq})`;
      } else {
        const bsPart = extra.paymentInfo.montoPagadoBs > 0
          ? ` (Bs. ${extra.paymentInfo.montoPagadoBs.toLocaleString("es-VE", { minimumFractionDigits: 2, maximumFractionDigits: 2 })})`
          : "";
        pRight.textContent = `${formatMoney(extra.paymentInfo.montoPagadoUsd)}${bsPart}`;
      }
      paidRow.append(pLeft, pRight);
      container.appendChild(paidRow);
    }

    if (extra.paymentInfo.pagadorDatos) {
      const payerRow = document.createElement("div");
      payerRow.className = "summary-row";
      const pyLeft = document.createElement("span");
      pyLeft.textContent = "Datos del pagador";
      const pyRight = document.createElement("strong");
      pyRight.textContent = extra.paymentInfo.pagadorDatos;
      payerRow.append(pyLeft, pyRight);
      container.appendChild(payerRow);
    }

    if (extra.paymentInfo.comprobanteDataUrl) {
      const proofWrap = document.createElement("div");
      proofWrap.style.marginTop = "8px";
      proofWrap.style.textAlign = "center";
      const proofLbl = document.createElement("span");
      proofLbl.className = "proof-status-text";
      proofLbl.textContent = "✓ Comprobante fotográfico enviado al taller";
      const proofImg = document.createElement("img");
      proofImg.className = "success-proof-thumb";
      proofImg.src = extra.paymentInfo.comprobanteDataUrl;
      proofImg.alt = "Comprobante enviado";
      proofWrap.append(proofLbl, proofImg);
      container.appendChild(proofWrap);
    }
  }

  const totalRow = document.createElement("div");
  totalRow.className = "summary-total";
  const totalLabel = document.createElement("span");
  totalLabel.textContent = "Total estimado";
  const totalVal = document.createElement("span");
  const bsTotal = formatBs(total);
  totalVal.textContent = bsTotal ? `${formatMoney(total)} (${bsTotal})` : formatMoney(total);
  totalRow.append(totalLabel, totalVal);
  container.appendChild(totalRow);
}

function renderStep4SummaryPill(totalAmount) {
  if (!el.step4SummaryPill) return;
  el.step4SummaryPill.replaceChildren();
  const subtotal = getSubtotalUsd();
  const deliveryFee = getDeliveryFeeUsd();
  const bsTotal = formatBs(totalAmount);

  const line1 = document.createElement("div");
  if (state.deliveryMethod === "delivery" && deliveryFee > 0) {
    line1.textContent = `Subtotal ${formatMoney(subtotal)} + Delivery ${formatMoney(deliveryFee)}`;
  } else if (state.deliveryMethod === "envio_nacional") {
    const courier = formatCourierLabel(state.envioEmpresa);
    line1.textContent = courier
      ? `Entrega: Envío nacional (${courier})`
      : "Entrega: Envío nacional";
  } else if (state.deliveryMethod === "retiro") {
    line1.textContent = "Entrega: Retiro en persona";
  } else {
    line1.textContent = `Subtotal ${formatMoney(subtotal)}`;
  }

  const line2 = document.createElement("strong");
  line2.textContent = bsTotal
    ? `Total: ${formatMoney(totalAmount)} (${bsTotal})`
    : `Total: ${formatMoney(totalAmount)}`;

  el.step4SummaryPill.append(line1, line2);

  if (state.paymentMode === "abono") {
    const payNow = getPayableUsd(totalAmount);
    const line3 = document.createElement("div");
    if (payNow > 0 && payNow < totalAmount) {
      const rest = Math.max(0, totalAmount - payNow);
      const binanceCmp = state.paymentMethod === "binance" ? calcBinanceComparison(payNow) : null;
      const nowLabel = (binanceCmp && binanceCmp.hasComparison)
        ? `${binanceCmp.usdtPayable.toFixed(2)} USDT`
        : formatMoney(payNow);
      line3.textContent = `Pagas ahora (Abono): ${nowLabel} • Resta: ${formatMoney(rest)}`;
    } else {
      line3.textContent = "Indica el monto de tu abono abajo";
    }
    el.step4SummaryPill.appendChild(line3);
  }
}

function updateSubmitButtonLabel(totalAmount) {
  const payingNow = state.paymentMode === "pago_completo" || state.paymentMode === "abono";
  const payingWithBinance = payingNow && state.paymentMethod === "binance";
  const payUsdNow = getPayableUsd(totalAmount);
  const binanceNow = payingWithBinance ? calcBinanceComparison(payUsdNow) : null;

  let submitLabel = `Enviar pedido • ${formatMoney(totalAmount)}`;
  if (state.paymentMode === "abono") {
    if (payUsdNow > 0 && payUsdNow < totalAmount) {
      submitLabel = (binanceNow && binanceNow.hasComparison)
        ? `Enviar pedido • Abono ${binanceNow.usdtPayable.toFixed(2)} USDT`
        : `Enviar pedido • Abono ${formatMoney(payUsdNow)}`;
    } else {
      submitLabel = "Enviar pedido • Indica tu abono";
    }
  } else if (state.paymentMode === "pago_completo") {
    submitLabel = (binanceNow && binanceNow.hasComparison)
      ? `Enviar pedido • ${binanceNow.usdtPayable.toFixed(2)} USDT`
      : `Enviar pedido • ${formatMoney(totalAmount)}`;
  }

  el.submitOrderBtn.textContent = state.submitting
    ? "Enviando pedido…"
    : submitLabel;
  el.submitOrderBtn.disabled = state.submitting;
}

function getDraftStorageKey() {
  return state.storeId ? `gm_order_draft_v1_${state.storeId}` : "";
}

let draftSaveTimer = null;
let draftBadgeTimer = null;

function saveDraftNow() {
  const key = getDraftStorageKey();
  if (!key || state.orderSubmitted) return;
  try {
    const payload = {
      savedAt: Date.now(),
      cartItems: state.cartItems,
      clientName: el.clientName.value,
      clientPhoneCode: el.clientPhoneCode.value,
      clientPhone: el.clientPhone.value,
      clientNotes: el.clientNotes.value,
      deliveryMethod: state.deliveryMethod,
      deliveryDireccion: state.deliveryDireccion,
      deliveryRef: state.deliveryRef,
      deliveryManualAddress: el.deliveryManualAddress.value,
      deliveryLat: state.deliveryLat,
      deliveryLng: state.deliveryLng,
      deliveryCostoUsd: state.deliveryCostoUsd,
      deliveryDistanciaKm: state.deliveryDistanciaKm,
      deliveryEtaText: state.deliveryEtaText,
      deliveryQuoteReady: state.deliveryQuoteReady,
      envioEmpresa: state.envioEmpresa,
      envioNombre: el.envioNombre.value,
      envioApellido: el.envioApellido.value,
      envioCedula: el.envioCedula.value,
      envioPhoneCode: el.envioPhoneCode ? el.envioPhoneCode.value : "VE|+58",
      envioTelefono: el.envioTelefono.value,
      envioOficina: el.envioOficina.value,
      paymentMode: state.paymentMode,
      paymentMethod: state.paymentMethod,
      abonoUsdInput: state.abonoUsdInput,
      payerBank: el.payerBankInput.value,
      payerPhone: el.payerPhoneInput.value,
      payerId: el.payerIdInput.value,
      payerBinance: el.payerBinanceInput.value,
      paymentRef: el.paymentRefInput.value
    };
    window.localStorage.setItem(key, JSON.stringify(payload));
    if (el.draftSavedBadge && state.cartItems.length > 0) {
      el.draftSavedBadge.classList.remove("hidden");
      if (draftBadgeTimer) clearTimeout(draftBadgeTimer);
      draftBadgeTimer = setTimeout(() => {
        if (el.draftSavedBadge) el.draftSavedBadge.classList.add("hidden");
      }, 1800);
    }
  } catch (_) {
    // Ignore storage quota / privacy mode errors
  }
}

function scheduleSaveDraft() {
  if (draftSaveTimer) clearTimeout(draftSaveTimer);
  draftSaveTimer = setTimeout(() => saveDraftNow(), 350);
}

function clearOrderDraft() {
  const key = getDraftStorageKey();
  if (!key) return;
  try {
    window.localStorage.removeItem(key);
  } catch (_) {}
  if (el.draftSavedBadge) el.draftSavedBadge.classList.add("hidden");
}

function restoreDraftIfPresent() {
  const key = getDraftStorageKey();
  if (!key || state.cartItems.length > 0) return;
  try {
    const raw = window.localStorage.getItem(key);
    if (!raw) return;
    const d = JSON.parse(raw);
    if (!d || typeof d !== "object") return;
    // Expire drafts older than 7 days
    if (d.savedAt && Date.now() - Number(d.savedAt) > 7 * 24 * 60 * 60 * 1000) {
      clearOrderDraft();
      return;
    }

    if (Array.isArray(d.cartItems)) {
      const validIds = new Set(state.products.map((p) => p.localId));
      state.cartItems = d.cartItems
        .filter((line) => line && validIds.has(Number(line.localId)) && Number(line.qty) > 0)
        .slice(0, 30)
        .map((line) => ({
          key: String(line.key || buildVariantKey(Number(line.localId), line.colorId || "", line.genero || "", line.pliegue || "")),
          localId: Number(line.localId),
          qty: Math.min(500, Math.max(1, Math.floor(Number(line.qty)))),
          colorId: String(line.colorId || ""),
          genero: String(line.genero || ""),
          pliegue: String(line.pliegue || "")
        }));
    }

    if (typeof d.clientName === "string") el.clientName.value = d.clientName;
    if (typeof d.clientPhoneCode === "string" && el.clientPhoneCode) el.clientPhoneCode.value = d.clientPhoneCode;
    if (typeof d.clientPhone === "string") el.clientPhone.value = d.clientPhone;
    if (typeof d.clientNotes === "string") el.clientNotes.value = d.clientNotes;

    if (typeof d.deliveryDireccion === "string") state.deliveryDireccion = d.deliveryDireccion;
    if (typeof d.deliveryRef === "string") {
      state.deliveryRef = d.deliveryRef;
      if (el.deliveryRefInput) el.deliveryRefInput.value = d.deliveryRef;
    }
    if (typeof d.deliveryManualAddress === "string") el.deliveryManualAddress.value = d.deliveryManualAddress;
    if (Number.isFinite(Number(d.deliveryLat)) && d.deliveryLat !== null) state.deliveryLat = Number(d.deliveryLat);
    if (Number.isFinite(Number(d.deliveryLng)) && d.deliveryLng !== null) state.deliveryLng = Number(d.deliveryLng);
    if (Number.isFinite(Number(d.deliveryCostoUsd))) state.deliveryCostoUsd = Number(d.deliveryCostoUsd);
    if (Number.isFinite(Number(d.deliveryDistanciaKm))) state.deliveryDistanciaKm = Number(d.deliveryDistanciaKm);
    if (typeof d.deliveryEtaText === "string") state.deliveryEtaText = d.deliveryEtaText;
    state.deliveryQuoteReady = Boolean(d.deliveryQuoteReady && state.deliveryLat !== null && state.deliveryLng !== null);
    if (state.deliveryDireccion && el.deliveryAddressInput) {
      el.deliveryAddressInput.value = state.deliveryDireccion;
    }

    if (typeof d.envioNombre === "string") el.envioNombre.value = d.envioNombre;
    if (typeof d.envioApellido === "string") el.envioApellido.value = d.envioApellido;
    if (typeof d.envioCedula === "string") el.envioCedula.value = d.envioCedula;
    if (typeof d.envioPhoneCode === "string" && el.envioPhoneCode) el.envioPhoneCode.value = d.envioPhoneCode;
    if (typeof d.envioTelefono === "string") el.envioTelefono.value = d.envioTelefono;
    if (typeof d.envioOficina === "string") el.envioOficina.value = d.envioOficina;
    if (typeof d.envioEmpresa === "string") setCourier(d.envioEmpresa);
    if (typeof d.deliveryMethod === "string") setDeliveryMethod(d.deliveryMethod);

    if (typeof d.abonoUsdInput === "string") {
      state.abonoUsdInput = d.abonoUsdInput;
      el.abonoUsdInput.value = d.abonoUsdInput;
    }
    if (typeof d.paymentMethod === "string") state.paymentMethod = d.paymentMethod;
    if (typeof d.paymentMode === "string") setPaymentMode(d.paymentMode);
    if (typeof d.payerBank === "string") el.payerBankInput.value = d.payerBank;
    if (typeof d.payerPhone === "string") el.payerPhoneInput.value = d.payerPhone;
    if (typeof d.payerId === "string") el.payerIdInput.value = d.payerId;
    if (typeof d.payerBinance === "string") el.payerBinanceInput.value = d.payerBinance;
    if (typeof d.paymentRef === "string") el.paymentRefInput.value = d.paymentRef;

    renderDeliveryQuoteCard();
  } catch (_) {
    // Ignore corrupted drafts
  }
}

function getLinesWithMissingOptions() {
  return getSelectedItems()
    .map(({ product, line }) => ({
      product,
      line,
      missing: getMissingOptionsForLine(line, product)
    }))
    .filter((entry) => entry.missing.length > 0);
}

function updateStepperUi(errorStep = 0) {
  if (!el.checkoutStepper) return;
  const buttons = el.checkoutStepper.querySelectorAll("button[data-step-btn]");
  buttons.forEach((btn) => {
    const stepNum = Number(btn.getAttribute("data-step-btn"));
    const isActive = stepNum === state.checkoutStep;
    const isCompleted = stepNum < state.checkoutStep || (stepNum < state.maxReachedStep && stepNum !== errorStep);
    btn.classList.toggle("active", isActive);
    btn.classList.toggle("completed", isCompleted && !isActive && stepNum !== errorStep);
    btn.classList.toggle("has-error", stepNum === errorStep);
    if (isActive) {
      btn.setAttribute("aria-current", "step");
    } else {
      btn.removeAttribute("aria-current");
    }
  });
}

function validateStep(step, focusFirst = true) {
  if (step === 1) {
    const selected = getSelectedItems();
    if (selected.length === 0) {
      setFormError("Agrega al menos un producto al carrito.");
      return false;
    }
    if (selected.length > 30) {
      setFormError("Puedes incluir hasta 30 líneas distintas por pedido.");
      return false;
    }
    const missingEntries = getLinesWithMissingOptions();
    if (missingEntries.length > 0) {
      renderStep1VariantWarning(missingEntries);
      setFormError("Revisa los detalles que faltan en los artículos marcados arriba antes de continuar.");
      return false;
    }
    renderStep1VariantWarning([]);
    setFormError("");
    return true;
  }

  if (step === 2) {
    let ok = true;
    let firstEl = null;
    const nombre = el.clientName.value.trim();
    const phoneDigits = normalizePhoneDigits(el.clientPhone.value);

    if (nombre.length < 2) {
      showFieldError(el.clientName, el.errClientName, "Escribe tu nombre completo (mínimo 2 letras).");
      ok = false;
      if (!firstEl) firstEl = el.clientName;
    } else {
      clearFieldError(el.clientName, el.errClientName);
    }

    if (phoneDigits.length < 7) {
      showFieldError(el.clientPhone, el.errClientPhone, "Ingresa un número de teléfono válido (mínimo 7 dígitos).");
      ok = false;
      if (!firstEl) firstEl = el.clientPhone;
    } else {
      clearFieldError(el.clientPhone, el.errClientPhone);
    }

    if (!ok && focusFirst && firstEl) firstEl.focus();
    if (ok) setFormError("");
    return ok;
  }

  if (step === 3) {
    let ok = true;
    let firstEl = null;
    clearFieldError(null, el.errDelivery);
    clearFieldError(el.deliveryManualAddress, el.errDeliveryManual);
    clearFieldError(null, el.errEnvioCourier);
    clearFieldError(el.envioNombre, el.errEnvioNombre);
    clearFieldError(el.envioApellido, el.errEnvioApellido);
    clearFieldError(el.envioCedula, el.errEnvioCedula);
    clearFieldError(el.envioTelefono, el.errEnvioTelefono);
    clearFieldError(el.envioOficina, el.errEnvioOficina);

    if (state.deliveryMethod === "delivery") {
      const mapsMode = canUseAutoDeliveryMap() && el.deliveryManualWrap.classList.contains("hidden");
      if (mapsMode) {
        if (state.deliveryLat === null || state.deliveryLng === null || !state.deliveryQuoteReady) {
          showFieldError(null, el.errDelivery, "Marca tu ubicación en el mapa o busca tu dirección para calcular el Delivery.");
          ok = false;
          firstEl = el.deliveryAddressInput;
        }
      } else if (!el.deliveryManualAddress.value.trim()) {
        showFieldError(el.deliveryManualAddress, el.errDeliveryManual, "Escribe tu dirección exacta para coordinar el Delivery.");
        ok = false;
        firstEl = el.deliveryManualAddress;
      }
    } else if (state.deliveryMethod === "envio_nacional") {
      if (!["mrw", "tealca", "zoom"].includes(state.envioEmpresa)) {
        showFieldError(null, el.errEnvioCourier, "Elige la empresa de envío nacional (MRW, Tealca o Zoom).");
        ok = false;
      } else {
        if (el.envioNombre.value.trim().length < 2) {
          showFieldError(el.envioNombre, el.errEnvioNombre, "Escribe el nombre del destinatario.");
          ok = false;
          if (!firstEl) firstEl = el.envioNombre;
        }
        if (el.envioApellido.value.trim().length < 2) {
          showFieldError(el.envioApellido, el.errEnvioApellido, "Escribe el apellido del destinatario.");
          ok = false;
          if (!firstEl) firstEl = el.envioApellido;
        }
        if (el.envioCedula.value.trim().length < 5) {
          showFieldError(el.envioCedula, el.errEnvioCedula, "Escribe una cédula válida del destinatario.");
          ok = false;
          if (!firstEl) firstEl = el.envioCedula;
        }
        if (normalizePhoneDigits(el.envioTelefono.value).length < 7) {
          showFieldError(el.envioTelefono, el.errEnvioTelefono, "Ingresa un teléfono válido (mínimo 7 dígitos).");
          ok = false;
          if (!firstEl) firstEl = el.envioTelefono;
        }
        if (!el.envioOficina.value.trim()) {
          showFieldError(
            el.envioOficina,
            el.errEnvioOficina,
            `Indica la oficina ${formatCourierLabel(state.envioEmpresa)} donde deseas recibir el paquete.`
          );
          ok = false;
          if (!firstEl) firstEl = el.envioOficina;
        }
      }
    }

    if (!ok && focusFirst && firstEl) firstEl.focus();
    if (ok) setFormError("");
    return ok;
  }

  if (step === 4) {
    const totalEstimado = getCartTotalUsd();
    clearFieldError(el.abonoUsdInput, el.errAbonoInput);
    clearFieldError(el.paymentRefInput, el.errPaymentRef);

    if (state.paymentMode === "pago_completo" || state.paymentMode === "abono") {
      const tabs = getAvailablePaymentTabs();
      if (tabs.length === 0 || !state.paymentMethod) {
        setFormError("No hay métodos de pago activos disponibles. Elige «Pagar luego».");
        return false;
      }
      if (state.paymentMode === "abono") {
        const payNow = getPayableUsd(totalEstimado);
        if (!(payNow > 0 && payNow < totalEstimado)) {
          showFieldError(
            el.abonoUsdInput,
            el.errAbonoInput,
            `El abono debe ser mayor a €0.00 y menor a ${formatMoney(totalEstimado)}.`
          );
          if (focusFirst) el.abonoUsdInput.focus();
          return false;
        }
      }
      if (!el.paymentRefInput.value.trim()) {
        showFieldError(
          el.paymentRefInput,
          el.errPaymentRef,
          "Ingresa el número de referencia o ID de transacción (te recomendamos adjuntar la foto del comprobante)."
        );
        if (focusFirst) el.paymentRefInput.focus();
        return false;
      }
    }
    setFormError("");
    return true;
  }

  return true;
}

function goToCheckoutStep(targetStep, { validate = false, scroll = true } = {}) {
  const clamped = Math.min(4, Math.max(1, Number(targetStep) || 1));
  if (validate && clamped > state.checkoutStep) {
    for (let s = state.checkoutStep; s < clamped; s++) {
      if (!validateStep(s, true)) {
        updateStepperUi(s);
        return false;
      }
    }
  }

  state.checkoutStep = clamped;
  if (clamped > state.maxReachedStep) state.maxReachedStep = clamped;

  const panels = [el.wizardStep1, el.wizardStep2, el.wizardStep3, el.wizardStep4];
  panels.forEach((panel, idx) => {
    if (panel) panel.classList.toggle("hidden", idx + 1 !== clamped);
  });

  if (clamped === 3 && state.deliveryMethod === "delivery") {
    ensureDeliveryMapInitialized().then(() => {
      if (deliveryMapInstance) {
        setTimeout(() => deliveryMapInstance.invalidateSize(), 150);
      }
    });
  }

  if (clamped === 4) {
    renderStep4SummaryPill(getCartTotalUsd());
    renderPaymentSection(getCartTotalUsd());
  }

  updateStepperUi(0);
  if (scroll && el.checkoutCard) {
    el.checkoutCard.scrollIntoView({ behavior: "smooth", block: "start" });
  }
  return true;
}

function setupWizardNavigation() {
  if (el.wizardNext1) {
    el.wizardNext1.addEventListener("click", () => goToCheckoutStep(2, { validate: true }));
  }
  if (el.wizardNext2) {
    el.wizardNext2.addEventListener("click", () => goToCheckoutStep(3, { validate: true }));
  }
  if (el.wizardNext3) {
    el.wizardNext3.addEventListener("click", () => goToCheckoutStep(4, { validate: true }));
  }
  document.querySelectorAll(".wizard-back-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      const step = Number(btn.getAttribute("data-step-back") || "1");
      goToCheckoutStep(step, { validate: false });
    });
  });
  if (el.checkoutStepper) {
    el.checkoutStepper.querySelectorAll("button[data-step-btn]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const target = Number(btn.getAttribute("data-step-btn") || "1");
        if (target <= state.checkoutStep) {
          goToCheckoutStep(target, { validate: false });
        } else {
          goToCheckoutStep(target, { validate: true });
        }
      });
    });
  }

  // Clear inline errors on input and auto-save draft
  const inputErrorBindings = [
    [el.clientName, el.errClientName],
    [el.clientPhone, el.errClientPhone],
    [el.deliveryManualAddress, el.errDeliveryManual],
    [el.envioNombre, el.errEnvioNombre],
    [el.envioApellido, el.errEnvioApellido],
    [el.envioCedula, el.errEnvioCedula],
    [el.envioTelefono, el.errEnvioTelefono],
    [el.envioOficina, el.errEnvioOficina],
    [el.paymentRefInput, el.errPaymentRef]
  ];
  for (const [inp, errEl] of inputErrorBindings) {
    if (!inp) continue;
    inp.addEventListener("input", () => {
      clearFieldError(inp, errEl);
      scheduleSaveDraft();
    });
  }

  const draftOnlyInputs = [
    el.clientPhoneCode,
    el.envioPhoneCode,
    el.clientNotes,
    el.payerBankInput,
    el.payerPhoneInput,
    el.payerIdInput,
    el.payerBinanceInput
  ];
  for (const inp of draftOnlyInputs) {
    if (!inp) continue;
    inp.addEventListener("input", scheduleSaveDraft);
    inp.addEventListener("change", scheduleSaveDraft);
  }
}

function renderCart() {
  const selected = getSelectedItems();
  const totalPieces = selected.reduce((sum, x) => sum + x.qty, 0);
  const totalAmount = getCartTotalUsd();

  if (state.orderSubmitted || selected.length === 0) {
    el.checkoutCard.classList.add("hidden");
    el.stickyBar.classList.add("hidden");
    return;
  }

  el.checkoutCard.classList.remove("hidden");
  el.stickyBar.classList.remove("hidden");

  renderSummaryInto(el.cartSummary, selected, totalAmount, { editable: true });

  const missingEntries = getLinesWithMissingOptions();
  renderStep1VariantWarning(missingEntries);

  renderStep4SummaryPill(totalAmount);
  renderPaymentSection(totalAmount);
  updateStepperUi(0);

  const bsSticky = formatBs(totalAmount);
  el.stickyTotal.textContent = bsSticky
    ? `${formatMoney(totalAmount)} • ${bsSticky}`
    : formatMoney(totalAmount);
  el.stickyCount.textContent =
    totalPieces === 1 ? "1 artículo" : `${totalPieces} artículos`;

  updateSubmitButtonLabel(totalAmount);
}

async function loadFirebaseConfig() {
  const injected = window.FIREBASE_CONFIG;
  if (injected && typeof injected === "object") {
    const apiKey = String(injected.apiKey || "").trim();
    const projectId = String(injected.projectId || "").trim();
    const authDomain = String(injected.authDomain || "").trim();
    const appId = String(injected.appId || "").trim();
    if (apiKey && projectId && authDomain) {
      return appId ? { apiKey, projectId, authDomain, appId } : { apiKey, projectId, authDomain };
    }
  }
  try {
    const response = await fetch("/__/firebase/init.json");
    if (response.ok) {
      const config = await response.json();
      if (config && config.apiKey && config.projectId) {
        return config;
      }
    }
  } catch (_) {
    // Ignorar cuando la página está alojada fuera de Firebase Hosting (por ejemplo, GitHub Pages).
  }
  throw new Error("CONFIG_MISSING");
}

async function init() {
  try {
    const firebaseConfig = await loadFirebaseConfig();
    const app = initializeApp(firebaseConfig);
    db = getFirestore(app, DATABASE_ID);
  } catch (err) {
    console.error(err);
    showMessage(
      "Sitio pendiente de configuración",
      "Falta agregar los datos públicos de tu app web de Firebase."
    );
    return;
  }

  const LAST_STORE_ID_KEY = "gm_last_store_id_v1";
  const params = new URLSearchParams(window.location.search);
  const urlStoreId = (params.get("t") || "").trim();
  const configDefaultStoreId = String(
    (window.FIREBASE_CONFIG && window.FIREBASE_CONFIG.defaultStoreId) ||
    window.DEFAULT_STORE_ID ||
    ""
  ).trim();
  let rememberedStoreId = "";
  try {
    rememberedStoreId = String(window.localStorage.getItem(LAST_STORE_ID_KEY) || "").trim();
  } catch (_) {}

  const storeId = ID_REGEX.test(urlStoreId)
    ? urlStoreId
    : (ID_REGEX.test(configDefaultStoreId)
        ? configDefaultStoreId
        : (ID_REGEX.test(rememberedStoreId) ? rememberedStoreId : ""));

  if (!ID_REGEX.test(storeId)) {
    showMessage(
      "Enlace incompleto",
      "Falta el identificador del taller (?t=...) al final del enlace. Abre o copia el enlace completo directamente desde la app (Pedido web → Copiar enlace)."
    );
    return;
  }
  if (ID_REGEX.test(urlStoreId)) {
    try {
      window.localStorage.setItem(LAST_STORE_ID_KEY, urlStoreId);
    } catch (_) {}
  }
  state.storeId = storeId;
  let hydratedFromCache = false;
  const cachedStore = readJsonCache(STORE_CACHE_PREFIX + storeId, STORE_CACHE_TTL_MS);
  if (cachedStore && Array.isArray(cachedStore.products)) {
    state.storeName = cachedStore.storeName || state.storeName;
    state.currency = "€";
    if (cachedStore.workshopPhone) state.workshopPhone = String(cachedStore.workshopPhone);
    document.title = `${state.storeName} — Catálogo`;
    el.storeTitle.textContent = state.storeName;
    if (Number(cachedStore.tasaEuroBcv) > 0) {
      state.bcvEuroRate = Number(cachedStore.tasaEuroBcv);
      state.bcvEuroUpdated = String(cachedStore.tasaEuroBcvActualizada || "");
    }
    if (cachedStore.workshopLocation) {
      state.workshopLocation = cachedStore.workshopLocation;
      const dirBtn = document.getElementById("workshop-directions-btn");
      if (dirBtn && cachedStore.workshopLocation.lat && cachedStore.workshopLocation.lng) {
        const { lat, lng } = cachedStore.workshopLocation;
        dirBtn.href = `https://www.openstreetmap.org/?mlat=${encodeURIComponent(lat)}&mlon=${encodeURIComponent(lng)}#map=16/${encodeURIComponent(lat)}/${encodeURIComponent(lng)}`;
      }
      const addrText = document.getElementById("workshop-address-text");
      if (addrText && cachedStore.workshopLocation.direccion) {
        addrText.textContent = cachedStore.workshopLocation.direccion;
      }
    }
    if (cachedStore.paymentMethods) state.paymentMethods = cachedStore.paymentMethods;
    state.catalogOptions = parseCatalogOptions(cachedStore.opcionesCatalogoJson);
    state.products = cachedStore.products;
    if (state.products.length > 4) el.searchWrap.classList.remove("hidden");
    restoreDraftIfPresent();
    renderRateBar();
    el.loadingView.classList.add("hidden");
    el.storeView.classList.remove("hidden");
    renderCatalog();
    renderCart();
    hydratedFromCache = true;
  }

  try {
    const storeSnap = await getDoc(doc(db, "tiendas", storeId));
    if (!storeSnap.exists()) {
      removeJsonCache(STORE_CACHE_PREFIX + storeId);
      showMessage(
        "Catálogo no disponible",
        "Este taller aún no ha publicado su catálogo web. Activa «Publicar catálogo web» desde la app y toca «Actualizar catálogo»."
      );
      return;
    }
    if (storeSnap.data().activa !== true) {
      removeJsonCache(STORE_CACHE_PREFIX + storeId);
      showMessage(
        "Catálogo no disponible",
        "En este momento este taller no está recibiendo pedidos en línea."
      );
      return;
    }

    const storeData = storeSnap.data();
    const rawStoreName = String(storeData.nombreTaller || "").trim();
    state.storeName = (
      !rawStoreName ||
      /^taller\s+de\s+corbatines\s+y\s+tirantes$/i.test(rawStoreName) ||
      /^suite\s*atelier$/i.test(rawStoreName)
    )
      ? "Giulia Modistería"
      : rawStoreName;
    state.currency = "€";
    state.workshopPhone = String(storeData.telefonoTaller || storeData.whatsappTaller || "").trim();
    document.title = `${state.storeName} — Catálogo`;
    el.storeTitle.textContent = state.storeName;

    const storedRate = Number(storeData.tasaEuroBcv || 0);
    if (Number.isFinite(storedRate) && storedRate > 0) {
      state.bcvEuroRate = storedRate;
      state.bcvEuroUpdated = String(storeData.tasaEuroBcvActualizada || "");
      state.bcvEuroSource = "taller";
    }

    const loc = storeData.ubicacionTaller;
    if (loc && typeof loc === "object") {
      const lat = Number(loc.lat);
      const lng = Number(loc.lng);
      if (Number.isFinite(lat) && Number.isFinite(lng) && (lat !== 0 || lng !== 0)) {
        state.workshopLocation = {
          lat,
          lng,
          direccion: String(loc.direccion || "")
        };
        const dirBtn = document.getElementById("workshop-directions-btn");
        if (dirBtn) {
          dirBtn.href = `https://www.openstreetmap.org/?mlat=${encodeURIComponent(lat)}&mlon=${encodeURIComponent(lng)}#map=16/${encodeURIComponent(lat)}/${encodeURIComponent(lng)}`;
        }
        const addrText = document.getElementById("workshop-address-text");
        if (addrText && state.workshopLocation.direccion) {
          addrText.textContent = state.workshopLocation.direccion;
        }
      }
    }

    state.paymentMethods = {
      cuentasNacionales: Array.isArray(storeData.cuentasNacionales)
        ? storeData.cuentasNacionales.filter((c) => c && c.banco && c.numeroCuenta)
        : [],
      pagosMoviles: Array.isArray(storeData.pagosMoviles)
        ? storeData.pagosMoviles.filter((p) => p && p.banco && p.telefono)
        : [],
      binance: storeData.binance &&
        typeof storeData.binance === "object" &&
        (storeData.binance.email || storeData.binance.telefono || storeData.binance.payId)
        ? {
            email: String(storeData.binance.email || ""),
            telefono: String(storeData.binance.telefono || ""),
            payId: String(storeData.binance.payId || "")
          }
        : null
    };
    const storeUpdatedMs = storeData.updatedAt && typeof storeData.updatedAt.toMillis === "function"
      ? storeData.updatedAt.toMillis()
      : 0;
    state.catalogOptions = parseCatalogOptions(storeData.opcionesCatalogoJson);
    renderRateBar();
    fetchLiveBcvEuroRate(false, { storeRate: storedRate, storeUpdatedMs });

    const catalogQuery = query(
      collection(db, "tiendas", storeId, "catalogo"),
      where("disponible", "==", true)
    );
    const catalogSnap = await getDocs(catalogQuery);
    const safeDataImgRegex = /^data:image\/(jpeg|png|webp);base64,[A-Za-z0-9+/=]+$/i;
    state.products = catalogSnap.docs
      .map((d) => {
        const data = d.data();
        const rawImg = typeof data.imagenDataUrl === "string" ? data.imagenDataUrl.trim() : "";
        const imagenDataUrl = safeDataImgRegex.test(rawImg) ? rawImg : "";
        return {
          localId: Number(data.localId),
          nombre: String(data.nombre || "Producto"),
          genero: String(data.genero || ""),
          precioVenta: Number(data.precioVenta || 0),
          imagenDataUrl,
        };
      })
      .filter((p) => Number.isInteger(p.localId) && p.localId > 0)
      .sort((a, b) => a.nombre.localeCompare(b.nombre, "es"));

    if (state.products.length > 4) {
      el.searchWrap.classList.remove("hidden");
    }

    el.loadingView.classList.add("hidden");
    el.storeView.classList.remove("hidden");
    restoreDraftIfPresent();
    renderCatalog();
    renderCart();
    if (typeof productosCtrl !== "undefined" && productosCtrl && typeof productosCtrl.refresh === "function") {
      productosCtrl.refresh();
    }

    // Guardar en caché local para cargas posteriores casi instantáneas (sin bloquear si excede cuota)
    writeJsonCache(STORE_CACHE_PREFIX + storeId, {
      storeName: state.storeName,
      currency: state.currency,
      workshopPhone: state.workshopPhone,
      tasaEuroBcv: state.bcvEuroRate,
      tasaEuroBcvActualizada: state.bcvEuroUpdated,
      workshopLocation: state.workshopLocation,
      paymentMethods: state.paymentMethods,
      opcionesCatalogoJson: storeData.opcionesCatalogoJson || "",
      products: state.products
    });
  } catch (err) {
    console.error(err);
    if (!hydratedFromCache) {
      showMessage(
        "Catálogo no disponible",
        "No se pudo cargar el catálogo. Verifica que el enlace sea correcto o intenta más tarde."
      );
    }
  }
}

let catalogSearchTimer = null;
el.searchInput.addEventListener("input", (e) => {
  state.search = e.target.value;
  if (catalogSearchTimer) clearTimeout(catalogSearchTimer);
  catalogSearchTimer = setTimeout(() => renderCatalog(), 140);
});

el.goCheckoutBtn.addEventListener("click", () => {
  if (getLinesWithMissingOptions().length > 0) {
    goToCheckoutStep(1, { validate: false, scroll: true });
  } else {
    el.checkoutCard.scrollIntoView({ behavior: "smooth", block: "start" });
  }
});

if (el.successCopyBtn) {
  el.successCopyBtn.addEventListener("click", () => {
    if (state.lastSuccessSummaryText) {
      copyTextWithFeedback(el.successCopyBtn, state.lastSuccessSummaryText);
    }
  });
}

el.newOrderBtn.addEventListener("click", () => {
  state.orderSubmitted = false;
  state.cartItems = [];
  state.activeEditKey.clear();
  state.search = "";
  el.searchInput.value = "";
  state.checkoutStep = 1;
  state.maxReachedStep = 1;
  state.lastPaymentModeTotalAtDeliveryAlert = 0;
  state.lastSuccessSummaryText = "";
  el.clientNotes.value = "";
  el.paymentRefInput.value = "";
  el.payerBankInput.value = "";
  el.payerPhoneInput.value = "";
  el.payerIdInput.value = "";
  el.payerBinanceInput.value = "";
  clearPaymentProof();
  state.abonoUsdInput = "";
  el.abonoUsdInput.value = "";
  state.deliveryCostoUsd = 0;
  state.deliveryDistanciaKm = 0;
  state.deliveryDireccion = "";
  state.deliveryRef = "";
  state.deliveryLat = null;
  state.deliveryLng = null;
  state.deliveryEtaText = "";
  state.deliveryQuoteReady = false;
  el.deliveryAddressInput.value = "";
  el.deliveryManualAddress.value = "";
  if (el.deliveryRefInput) el.deliveryRefInput.value = "";
  hideDeliverySearchResults();
  if (customerMarker && deliveryMapInstance) {
    deliveryMapInstance.removeLayer(customerMarker);
    customerMarker = null;
  }
  clearRouteVisuals();
  renderDeliveryQuoteCard();
  setDeliveryRouteError("");

  state.envioEmpresa = "";
  el.envioNombre.value = "";
  el.envioApellido.value = "";
  el.envioCedula.value = "";
  if (el.envioPhoneCode) el.envioPhoneCode.value = "VE|+58";
  el.envioTelefono.value = "";
  el.envioOficina.value = "";
  setCourier("");
  setDeliveryMethod("retiro");
  setPaymentMode("pagar_luego");
  clearAllInlineErrors();
  clearOrderDraft();
  goToCheckoutStep(1, { validate: false, scroll: false });
  el.successView.classList.add("hidden");
  el.storeView.classList.remove("hidden");
  renderCatalog();
  renderCart();
  el.storeView.scrollIntoView({ behavior: "smooth", block: "start" });
});

el.orderForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  if (state.submitting) return;

  for (let s = 1; s <= 4; s++) {
    if (!validateStep(s, true)) {
      goToCheckoutStep(s, { validate: false, scroll: true });
      updateStepperUi(s);
      return;
    }
  }

  const selected = getSelectedItems();
  const nombre = el.clientName.value.trim();
  const telefonoRaw = el.clientPhone.value.trim();
  const notas = el.clientNotes.value.trim();
  const telefono = formatPhoneWithCountryCode(el.clientPhoneCode.value, telefonoRaw);

  let deliveryCostoUsd = 0;
  let deliveryDistanciaKm = 0;
  let deliveryDireccion = "";
  let deliveryLat = null;
  let deliveryLng = null;

  if (state.deliveryMethod === "delivery") {
    const mapsMode = canUseAutoDeliveryMap() && el.deliveryManualWrap.classList.contains("hidden");
    const refExtra = (el.deliveryRefInput ? el.deliveryRefInput.value : state.deliveryRef).trim();
    if (mapsMode) {
      deliveryCostoUsd = getDeliveryFeeUsd();
      deliveryDistanciaKm = Number(Math.max(0, state.deliveryDistanciaKm).toFixed(2));
      const baseAddr = (state.deliveryDireccion || el.deliveryAddressInput.value.trim());
      deliveryDireccion = (refExtra ? `${baseAddr} — Ref: ${refExtra}` : baseAddr).slice(0, 300);
      deliveryLat = state.deliveryLat;
      deliveryLng = state.deliveryLng;
    } else {
      const baseAddr = el.deliveryManualAddress.value.trim();
      deliveryDireccion = (refExtra ? `${baseAddr} — Ref: ${refExtra}` : baseAddr).slice(0, 300);
    }
  }

  let envioEmpresa = "";
  let envioNombre = "";
  let envioApellido = "";
  let envioCedula = "";
  let envioTelefono = "";
  let envioOficina = "";

  if (state.deliveryMethod === "envio_nacional") {
    envioEmpresa = state.envioEmpresa;
    envioNombre = el.envioNombre.value.trim().slice(0, 100);
    envioApellido = el.envioApellido.value.trim().slice(0, 100);
    envioCedula = el.envioCedula.value.trim().slice(0, 40);
    const envioCode = el.envioPhoneCode ? el.envioPhoneCode.value : "VE|+58";
    envioTelefono = formatPhoneWithCountryCode(envioCode, el.envioTelefono.value.trim()).slice(0, 40);
    envioOficina = el.envioOficina.value.trim().slice(0, 300);
  }

  const totalEstimado = getCartTotalUsd();

  const modalidadPago = state.paymentMode;
  let metodoPago = "";
  let cuentaPagoDestino = "";
  let montoPagadoUsd = 0;
  let montoPagadoBs = 0;
  let referenciaPago = "";
  const tasaEuroBcvUsada = Number.isFinite(state.bcvEuroRate) && state.bcvEuroRate > 0
    ? Number(state.bcvEuroRate.toFixed(4))
    : 0;

  let binanceUsdtReportado = 0;
  let binanceEuroBsReportado = 0;
  let pagadorDatos = "";
  let comprobanteDataUrl = "";
  if (modalidadPago === "pago_completo" || modalidadPago === "abono") {
    metodoPago = state.paymentMethod;
    montoPagadoUsd = modalidadPago === "pago_completo"
      ? totalEstimado
      : getPayableUsd(totalEstimado);

    if (metodoPago === "pago_movil" || metodoPago === "banco_nacional") {
      montoPagadoBs = calcBsNumeric(montoPagadoUsd);
    } else if (metodoPago === "binance") {
      const cmp = calcBinanceComparison(montoPagadoUsd);
      if (cmp.hasComparison) {
        binanceUsdtReportado = cmp.usdtPayable;
        binanceEuroBsReportado = cmp.euroBs;
      }
    }
    cuentaPagoDestino = buildSelectedAccountSummary(montoPagadoUsd).slice(0, 160);
    pagadorDatos = buildPayerDataSummary(metodoPago);
    comprobanteDataUrl = (state.comprobanteDataUrl && SAFE_PROOF_DATA_URL_REGEX.test(state.comprobanteDataUrl))
      ? state.comprobanteDataUrl.slice(0, 350000)
      : "";
    referenciaPago = el.paymentRefInput.value.trim().slice(0, 120);
  }

  setFormError("");
  state.submitting = true;
  renderCart();

  try {
    const selectedSnapshot = selected.map(({ product, qty, line }) => ({
      product,
      qty,
      unitPrice: getLineUnitPrice(line, product),
      variantParts: formatLineVariantParts(line, product)
    }));

    const itemsPayload = selectedSnapshot.map(({ product, qty, unitPrice, variantParts }) => {
      const hasGenderInVariant = variantParts.some((vp) => ALL_GENDERS.includes(vp));
      const baseParts = [];
      if (product.genero && !isMultiGenderLabel(product.genero) && !hasGenderInVariant) {
        baseParts.push(product.genero);
      }
      const metaParts = [...baseParts, ...variantParts];
      const nombreConOpciones = metaParts.length > 0
        ? `${product.nombre} (${metaParts.join(" • ")})`
        : product.nombre;
      // Strict firestore.rules allowlist: only these 4 keys
      return {
        productoId: product.localId,
        nombreProducto: nombreConOpciones.slice(0, 200),
        cantidad: qty,
        precioUnitario: unitPrice,
      };
    });

    const orderId = generateOrderId();
    const orderCode = formatOrderCode(orderId);
    const orderPayload = {
      storeId: state.storeId,
      clienteUid: "public_web",
      clienteNombre: nombre.slice(0, 150),
      clienteTelefono: telefono.slice(0, 40),
      metodoEntrega: state.deliveryMethod,
      deliveryCostoUsd,
      deliveryDistanciaKm,
      deliveryDireccion,
      envioEmpresa,
      envioNombre,
      envioApellido,
      envioCedula,
      envioTelefono,
      envioOficina,
      modalidadPago,
      metodoPago,
      cuentaPagoDestino,
      montoPagadoUsd,
      montoPagadoBs,
      tasaEuroBcvUsada,
      referenciaPago,
      pagadorDatos,
      comprobanteDataUrl,
      notas: notas.slice(0, 500),
      items: itemsPayload,
      totalEstimado,
      estado: "pendiente",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (deliveryLat !== null && deliveryLng !== null) {
      orderPayload.deliveryLat = deliveryLat;
      orderPayload.deliveryLng = deliveryLng;
    }

    await setDoc(doc(db, "tiendas", state.storeId, "pedidos_web", orderId), orderPayload);

    if (el.successOrderCode) {
      el.successOrderCode.textContent = `Código de pedido: ${orderCode}`;
      el.successOrderCode.classList.remove("hidden");
    }
    el.successTitle.textContent = `¡Gracias, ${nombre}!`;
    el.successSubtitle.textContent = modalidadPago === "pago_completo"
      ? "⚡ Recibimos tu pedido y los datos del pago. En cuanto el taller confirme la transferencia, inicia fabricación inmediata."
      : "El taller ya lo recibió en su lista de pedidos pendientes.";

    renderSummaryInto(el.successSummary, selectedSnapshot, totalEstimado, {
      deliveryMethod: state.deliveryMethod,
      deliveryCostoUsd,
      deliveryDireccion,
      envioEmpresa,
      envioOficina,
      paymentInfo: {
        modalidadPago,
        metodoPago,
        montoPagadoUsd,
        montoPagadoBs,
        binanceUsdt: binanceUsdtReportado,
        euroBs: binanceEuroBsReportado,
        referenciaPago,
        pagadorDatos,
        comprobanteDataUrl
      }
    });

    const summaryLines = [
      `*${state.storeName}* — Pedido *${orderCode}*`,
      `Cliente: ${nombre} (${telefono})`,
      "",
      ...itemsPayload.map((it) => `• ${it.cantidad} × ${it.nombreProducto} — ${formatMoney(it.cantidad * it.precioUnitario)}`),
      ""
    ];
    if (state.deliveryMethod === "delivery" && deliveryCostoUsd > 0) {
      summaryLines.push(`Delivery: ${formatMoney(deliveryCostoUsd)}`);
    }
    summaryLines.push(`Entrega: ${formatDeliveryLabel(state.deliveryMethod, envioEmpresa)}`);
    if (deliveryDireccion) summaryLines.push(`Dirección: ${deliveryDireccion}`);
    if (envioOficina) summaryLines.push(`Oficina: ${envioOficina}`);
    summaryLines.push(`Pago: ${formatPaymentModeLabel(modalidadPago)}`);
    if (referenciaPago) summaryLines.push(`Ref.: ${referenciaPago}`);
    const bsTotalTxt = formatBs(totalEstimado);
    summaryLines.push(`Total: ${formatMoney(totalEstimado)}${bsTotalTxt ? ` (${bsTotalTxt})` : ""}`);
    if (notas) summaryLines.push(`Notas: ${notas}`);

    state.lastSuccessSummaryText = summaryLines.join("\n");
    if (el.successWhatsappBtn) {
      const waDigits = normalizePhoneDigits(state.workshopPhone);
      const waBase = waDigits ? `https://wa.me/${waDigits}` : "https://wa.me/";
      el.successWhatsappBtn.href = `${waBase}?text=${encodeURIComponent(state.lastSuccessSummaryText)}`;
    }

    state.orderSubmitted = true;
    state.cartItems = [];
    state.activeEditKey.clear();
    clearPaymentProof();
    clearOrderDraft();
    el.storeView.classList.add("hidden");
    el.checkoutCard.classList.add("hidden");
    el.stickyBar.classList.add("hidden");
    el.successView.classList.remove("hidden");
    el.successView.scrollIntoView({ behavior: "smooth", block: "center" });
  } catch (err) {
    console.error(err);
    const code = err && err.code ? String(err.code) : "";
    if (code === "permission-denied") {
      setFormError("Este catálogo pausó los pedidos en este momento o revisa los datos del pedido.");
    } else {
      setFormError("No se pudo enviar el pedido. Revisa tu conexión e intenta de nuevo.");
    }
  } finally {
    state.submitting = false;
    renderCart();
  }
});

const GALERIA_PRODUCTOS = [
  {
    id: "corbatas",
    nombre: "Corbatas",
    subtitulo: "Confección a mano para caballeros, damas y niños en variedad de colores.",
    nota: "Variedad de colores disponibles — consulta cuál estás buscando.",
    precios: [
      { label: "Caballero", precio: "14€" },
      { label: "Dama", precio: "14€" },
      { label: "Ajustable", precio: "12€" },
      { label: "Niño ajustable", precio: "10€" }
    ],
    fotos: [
      {
        src: "./assets/corbatas-adulto-enrollada.webp",
        tag: "Corbata adulto",
        label: "Clásica enrollada",
        fit: "contain",
        alt: "Corbata clásica de adulto enrollada color negro confeccionada por Giulia Modistería",
        caption: "Corbata de adulto · Confección clásica en negro y variedad de colores"
      },
      {
        src: "./assets/corbatas-adulto-extendida.webp",
        tag: "Corbata adulto",
        label: "Clásica extendida",
        fit: "contain",
        alt: "Corbata clásica de adulto extendida color negro confeccionada por Giulia Modistería",
        caption: "Corbata de adulto · Corte tradicional a mano en negro y variedad de colores"
      },
      {
        src: "./assets/corbatas-ajustable-intermedia.webp",
        tag: "Corbata ajustable",
        label: "Ajustable intermedia",
        fit: "contain",
        alt: "Corbata ajustable intermedia color negro con nudo armado confeccionada por Giulia Modistería",
        caption: "Corbata Ajustable Intermedia · Práctica y elegante con banda graduable"
      },
      {
        src: "./assets/corbatas-ajustable-nino.webp",
        tag: "Corbata niño",
        label: "Ajustable niño",
        fit: "contain",
        alt: "Corbata ajustable para niño color negro con nudo armado confeccionada por Giulia Modistería",
        caption: "Corbata Ajustable Niño · Nudo reforzado y banda graduable en variedad de colores"
      },
      {
        src: "./assets/corbatas-01-modelos-precios.webp",
        tag: "Modelos y precios",
        label: "10€ – 14€",
        alt: "Corbatas: modelos y precios — caballero 14€, dama 14€, ajustable 12€ y niño ajustable 10€",
        caption: "Corbatas · Caballero 14€ · Dama 14€ · Ajustable 12€ · Niño ajustable 10€"
      },
      {
        src: "./assets/corbatas-02-detalle-nudo.webp",
        tag: "Detalles",
        label: "Collar y nudo reforzado",
        alt: "Corbatas en detalle: rosada clásica, corbata para collar de dama vinotinto y corbata niño ajustable con nudo reforzado roja",
        caption: "Corbata para collar de dama y corbata niño ajustable con nudo reforzado"
      },
      {
        src: "./assets/corbatas-03-reales.webp",
        tag: "Fotos reales",
        label: "Vinotinto y negro",
        alt: "Fotos reales de corbatas satinadas en color vinotinto y negro ajustable",
        caption: "Fotos reales · Acabado en tonos vinotinto y negro"
      }
    ]
  },
  {
    id: "tirantes",
    nombre: "Tirantes",
    subtitulo: "Tirantes de liga con ajuste de dientes internos y tirantes de tela elaborados a mano con herrajes metálicos ajustables.",
    nota: "Liga: tonos 1, 2, 3, 5, 7, 9, 10, 11, 14 (12€) y tono 28 (14€) · Tela: tonos 8, 16, 17, 19–27 (14€).",
    precios: [
      { label: "De liga", precio: "12€" },
      { label: "De liga (tono 28)", precio: "14€" },
      { label: "De tela", precio: "14€" }
    ],
    fotos: [
      {
        src: "./assets/tirante-negro.webp",
        tag: "Tirante clásico",
        label: "Herrajes metálicos",
        fit: "contain",
        alt: "Tirante clásico color negro con herrajes metálicos ajustables y broches de presión",
        caption: "Tirante clásico · Herrajes metálicos ajustables y broches de sujeción en variedad de colores"
      },
      {
        src: "./assets/tirantes-01-catalogo.webp",
        tag: "Catálogo",
        label: "Liga y tela · Colores disponibles",
        alt: "Tirantes de liga (12€ y tono 28 a 14€) y tirantes de tela hechos a mano (14€) con carta de colores disponibles",
        caption: "Tirantes de liga (12€ · tono 28: 14€) y tirantes de tela hechos a mano (14€)"
      }
    ]
  },
  {
    id: "corbatines",
    nombre: "Corbatines",
    subtitulo: "Telas satinadas, mate y brillantes con opción de corbatín sencillo o doble y elección de pliegue.",
    nota: "Elige tu tipo de pliegue (1 o 2) sin costo adicional · Puedes consultar por otros colores.",
    precios: [
      { label: "Sencillo", precio: "8€" },
      { label: "Doble", precio: "10€" }
    ],
    fotos: [
      {
        src: "./assets/corbatin-un-pliegue.webp",
        tag: "Corbatín 1 pliegue",
        label: "1 pliegue",
        fit: "contain",
        alt: "Corbatín negro de 1 pliegue confeccionado a mano por Giulia Modistería",
        caption: "Corbatín de 1 pliegue · Banda ajustable y confección artesanal en variedad de colores"
      },
      {
        src: "./assets/corbatin-dos-pliegues.webp",
        tag: "Corbatín 2 pliegues",
        label: "2 pliegues",
        fit: "contain",
        alt: "Corbatín negro de 2 pliegues confeccionado a mano por Giulia Modistería",
        caption: "Corbatín de 2 pliegues · Acabado clásico de doble pliegue en variedad de colores"
      },
      {
        src: "./assets/corbatin-femenino.webp",
        tag: "Corbatín Femenino",
        label: "Femenino",
        fit: "contain",
        alt: "Corbatín femenino satinado negro de lazo confeccionado a mano por Giulia Modistería",
        caption: "Corbatín Femenino · Diseño de lazo satinado hecho a mano en variedad de colores"
      },
      {
        src: "./assets/corbatines-01-telas-colores.webp",
        tag: "Telas y colores",
        label: "Satinado, mate y brillante",
        alt: "Corbatines: tipos de tela (satinada, mate y brillante), carta de colores 1 al 28, corbatín sencillo 8€ y doble 10€",
        caption: "Corbatines · Telas satinadas (1–12, 28), mate (13–18) y brillantes (19–27)"
      },
      {
        src: "./assets/corbatines-02-modelos-pliegues.webp",
        tag: "Modelos y pliegues",
        label: "Sencillo 8€ · Doble 10€",
        alt: "Corbatín sencillo de una capa (8€), corbatín doble de doble capa (10€) y tipos de pliegue 1 y 2 sin costo adicional",
        caption: "Sencillo 8€ (1 capa) · Doble 10€ (doble capa) · Pliegue 1 o 2 sin costo adicional"
      }
    ]
  }
];

const CLIENTES_SATISFECHOS_ITEMS = [
  {
    src: "./assets/clientes-01-nino-beige.webp",
    alt: "Cliente satisfecho: niño con corbatín y tirantes beige tono 14",
    caption: "Conjunto clásico de corbatín y tirantes en tono 14 · @Giulia.Modisteria"
  },
  {
    src: "./assets/clientes-02-boda-pajes.webp",
    alt: "Clientes satisfechos: pajes de boda en verde bosque tono 17",
    caption: "Boda · Pajes con corbatines y tirantes verde bosque (tono 17)"
  },
  {
    src: "./assets/clientes-03-boda-novios.webp",
    alt: "Clientes satisfechos: novio en boda con corbatín verde esmeralda tono 19",
    caption: "Boda · Novio en traje y corbatín verde esmeralda (tono 19)"
  },
  {
    src: "./assets/clientes-04-nino-gris.webp",
    alt: "Cliente satisfecho: niño con camisa negra, corbatín y tirantes gris perla",
    caption: "Evento formal · Corbatín y tirantes en gris perla"
  },
  {
    src: "./assets/clientes-05-adultos.webp",
    alt: "Clientes satisfechos: adultos con corbatines y tirantes",
    caption: "Adultos · Corbatines y tirantes para gala, eventos y coctelería"
  },
  {
    src: "./assets/clientes-06-ninos-varios.webp",
    alt: "Clientes satisfechos: niños con corbatines y tirantes en distintos colores",
    caption: "Niños · Corbatines y tirantes para celebraciones, graduaciones y tono 14"
  }
];

function createGalleryLightbox() {
  const lightbox = document.getElementById("clientes-lightbox");
  const lbImage = document.getElementById("lightbox-image");
  const lbCounter = document.getElementById("lightbox-counter");
  const lbCaption = document.getElementById("lightbox-caption");
  const lbClose = document.getElementById("lightbox-close-btn");
  const lbPrev = document.getElementById("lightbox-prev-btn");
  const lbNext = document.getElementById("lightbox-next-btn");
  if (!lightbox || !lbImage || !lbCounter || !lbCaption || !lbClose || !lbPrev || !lbNext) {
    return { open: () => {} };
  }

  let currentItems = [];
  let activeIndex = 0;
  let lastTrigger = null;
  let touchStartX = null;

  function renderActive() {
    if (!currentItems.length) return;
    const item = currentItems[activeIndex];
    lbImage.src = item.src;
    lbImage.alt = item.alt;
    lbCounter.textContent = `${activeIndex + 1} / ${currentItems.length}`;
    lbCaption.textContent = item.caption;
    const hideNav = currentItems.length <= 1;
    lbPrev.classList.toggle("hidden", hideNav);
    lbNext.classList.toggle("hidden", hideNav);
  }

  function open(items, index, triggerEl, ariaLabel) {
    if (!Array.isArray(items) || !items.length) return;
    currentItems = items;
    activeIndex = (index + items.length) % items.length;
    lastTrigger = triggerEl || null;
    if (ariaLabel) {
      lightbox.setAttribute("aria-label", ariaLabel);
    }
    renderActive();
    lightbox.classList.remove("hidden");
    document.body.style.overflow = "hidden";
    lbClose.focus();
  }

  function closeLightbox() {
    if (lightbox.classList.contains("hidden")) return;
    lightbox.classList.add("hidden");
    document.body.style.overflow = "";
    lbImage.src = "";
    if (lastTrigger && typeof lastTrigger.focus === "function") {
      lastTrigger.focus();
    }
  }

  function step(delta) {
    if (currentItems.length <= 1) return;
    activeIndex = (activeIndex + delta + currentItems.length) % currentItems.length;
    renderActive();
  }

  lbClose.addEventListener("click", closeLightbox);
  lbPrev.addEventListener("click", () => step(-1));
  lbNext.addEventListener("click", () => step(1));

  lightbox.addEventListener("click", (event) => {
    if (event.target === lightbox) {
      closeLightbox();
    }
  });

  lightbox.addEventListener("touchstart", (event) => {
    if (event.touches && event.touches.length === 1) {
      touchStartX = event.touches[0].clientX;
    }
  }, { passive: true });

  lightbox.addEventListener("touchend", (event) => {
    if (touchStartX === null || !event.changedTouches || event.changedTouches.length !== 1) {
      touchStartX = null;
      return;
    }
    const deltaX = event.changedTouches[0].clientX - touchStartX;
    touchStartX = null;
    if (Math.abs(deltaX) >= 48) {
      step(deltaX < 0 ? 1 : -1);
    }
  }, { passive: true });

  document.addEventListener("keydown", (event) => {
    if (lightbox.classList.contains("hidden")) return;
    if (event.key === "Escape") {
      event.preventDefault();
      closeLightbox();
    } else if (event.key === "ArrowLeft") {
      event.preventDefault();
      step(-1);
    } else if (event.key === "ArrowRight") {
      event.preventDefault();
      step(1);
    }
  });

  return { open };
}

function setupProductosMenuAndGallery(lightboxCtrl) {
  const menuBtn = document.getElementById("productos-menu-btn");
  const dropdown = document.getElementById("productos-dropdown");
  const section = document.getElementById("productos-galeria");
  const titleEl = document.getElementById("productos-galeria-title");
  const subtitleEl = document.getElementById("productos-galeria-subtitle");
  const noteEl = document.getElementById("productos-galeria-note");
  const tabsEl = document.getElementById("productos-galeria-tabs");
  const gridEl = document.getElementById("productos-galeria-grid");

  if (!menuBtn || !dropdown || !section || !titleEl || !subtitleEl || !noteEl || !tabsEl || !gridEl) {
    return;
  }

  let activeCategoryId = GALERIA_PRODUCTOS[0]?.id || "";

  function setMenuOpen(open) {
    dropdown.classList.toggle("hidden", !open);
    menuBtn.setAttribute("aria-expanded", open ? "true" : "false");
  }

  function renderDropdownAndTabs() {
    dropdown.innerHTML = "";
    tabsEl.innerHTML = "";
    tabsEl.classList.toggle("hidden", GALERIA_PRODUCTOS.length <= 1);

    GALERIA_PRODUCTOS.forEach((cat) => {
      const item = document.createElement("button");
      item.type = "button";
      item.className = "productos-dropdown-item" + (cat.id === activeCategoryId ? " active" : "");
      item.setAttribute("role", "menuitem");
      item.setAttribute("data-category-id", cat.id);

      const nameSpan = document.createElement("span");
      nameSpan.textContent = cat.nombre;

      const countSpan = document.createElement("span");
      countSpan.className = "productos-dropdown-count";
      countSpan.textContent = cat.fotos.length === 1 ? "1 foto" : `${cat.fotos.length} fotos`;

      item.appendChild(nameSpan);
      item.appendChild(countSpan);
      item.addEventListener("click", () => {
        selectCategory(cat.id, true);
        setMenuOpen(false);
      });
      dropdown.appendChild(item);

      if (GALERIA_PRODUCTOS.length > 1) {
        const tabBtn = document.createElement("button");
        tabBtn.type = "button";
        tabBtn.className = "categoria-tab-btn" + (cat.id === activeCategoryId ? " active" : "");
        tabBtn.setAttribute("role", "tab");
        tabBtn.setAttribute("aria-selected", cat.id === activeCategoryId ? "true" : "false");
        tabBtn.textContent = cat.nombre;
        tabBtn.addEventListener("click", () => selectCategory(cat.id, false));
        tabsEl.appendChild(tabBtn);
      }
    });
  }

  function renderActiveCategory() {
    const cat = GALERIA_PRODUCTOS.find((c) => c.id === activeCategoryId) || GALERIA_PRODUCTOS[0];
    if (!cat) return;

    titleEl.textContent = cat.nombre;
    subtitleEl.textContent = cat.subtitulo || "";

    const livePrices = Array.isArray(state.products)
      ? state.products
          .filter((p) => detectProductCategory(p.nombre) === cat.id)
          .flatMap((p) => {
            const genders = getEnabledGendersForProduct(p);
            const prices = genders.length > 0
              ? genders.map((g) => Number(getPriceOverrideForProduct(p, g) || p.precioVenta || 0))
              : [Number(p.precioVenta || 0)];
            return prices.filter((v) => Number.isFinite(v) && v > 0);
          })
      : [];
    const livePriceRangeTxt = livePrices.length > 0
      ? (() => {
          const minP = Math.min(...livePrices);
          const maxP = Math.max(...livePrices);
          return minP === maxP
            ? `Precio vigente en catálogo: ${formatMoney(minP)}.`
            : `Precios vigentes en catálogo: ${formatMoney(minP)} – ${formatMoney(maxP)}.`;
        })()
      : "";
    const noteText = [livePriceRangeTxt, cat.nota || ""].filter(Boolean).join(" ");
    if (noteText) {
      noteEl.textContent = noteText;
      noteEl.classList.remove("hidden");
    } else {
      noteEl.textContent = "";
      noteEl.classList.add("hidden");
    }

    gridEl.innerHTML = "";
    gridEl.classList.toggle("single-item", cat.fotos.length === 1);
    gridEl.classList.toggle("two-items", cat.fotos.length === 2);
    cat.fotos.forEach((foto, idx) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "cliente-card";
      btn.setAttribute("aria-label", `Ver foto de ${cat.nombre}: ${foto.label}`);

      const imgWrap = document.createElement("span");
      imgWrap.className = "cliente-img-wrap";

      const img = document.createElement("img");
      img.className = foto.fit === "contain" ? "cliente-img cliente-img-contain" : "cliente-img";
      img.src = foto.src;
      img.alt = foto.alt;
      img.loading = "lazy";
      img.decoding = "async";

      const badge = document.createElement("span");
      badge.className = "cliente-zoom-badge";
      badge.setAttribute("aria-hidden", "true");
      badge.textContent = "⤢";

      imgWrap.appendChild(img);
      imgWrap.appendChild(badge);

      const caption = document.createElement("span");
      caption.className = "cliente-caption";

      const tag = document.createElement("span");
      tag.className = "cliente-tag";
      tag.textContent = foto.tag;

      const label = document.createElement("span");
      label.className = "cliente-label";
      label.textContent = foto.label;

      caption.appendChild(tag);
      caption.appendChild(label);

      btn.appendChild(imgWrap);
      btn.appendChild(caption);

      btn.addEventListener("click", () => {
        lightboxCtrl.open(cat.fotos, idx, btn, `Galería de ${cat.nombre}`);
      });

      gridEl.appendChild(btn);
    });
  }

  function selectCategory(categoryId, shouldScroll) {
    activeCategoryId = categoryId;
    renderDropdownAndTabs();
    renderActiveCategory();
    if (shouldScroll) {
      section.scrollIntoView({ behavior: "smooth", block: "start" });
    }
  }

  menuBtn.addEventListener("click", (event) => {
    event.stopPropagation();
    const isOpen = !dropdown.classList.contains("hidden");
    setMenuOpen(!isOpen);
  });

  document.addEventListener("click", (event) => {
    if (!dropdown.classList.contains("hidden") && !event.target.closest(".productos-menu-wrap")) {
      setMenuOpen(false);
    }
  });

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && !dropdown.classList.contains("hidden")) {
      setMenuOpen(false);
      menuBtn.focus();
    }
  });

  const orderBtn = document.getElementById("productos-galeria-order-btn");
  if (orderBtn) {
    orderBtn.addEventListener("click", () => {
      const cat = GALERIA_PRODUCTOS.find((c) => c.id === activeCategoryId) || GALERIA_PRODUCTOS[0];
      const keywordMap = {
        corbatas: "corbata",
        corbatines: "corbatín",
        tirantes: "tirante"
      };
      const kw = (cat && keywordMap[cat.id]) || "";
      if (el.searchInput && kw) {
        el.searchInput.value = kw;
        state.search = kw;
        renderCatalog();
      }
      const catalogSection = document.getElementById("catalogo-pedidos");
      if (catalogSection) {
        catalogSection.scrollIntoView({ behavior: "smooth", block: "start" });
      }
    });
  }

  renderDropdownAndTabs();
  renderActiveCategory();
  return { selectCategory, refresh: renderActiveCategory };
}

function setupHeroAndSeals(productosCtrl) {
  document.querySelectorAll("[data-hero-cat]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const catId = btn.getAttribute("data-hero-cat");
      if (catId && productosCtrl) {
        productosCtrl.selectCategory(catId, true);
      }
    });
  });

  document.querySelectorAll("[data-seal-target]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const target = btn.getAttribute("data-seal-target");
      if (target === "clientes") {
        const elClientes = document.getElementById("clientes-satisfechos");
        if (elClientes) elClientes.scrollIntoView({ behavior: "smooth", block: "start" });
      } else if (target && productosCtrl) {
        productosCtrl.selectCategory(target, true);
      }
    });
  });
}

function setupClientesLightbox(lightboxCtrl) {
  const grid = document.getElementById("clientes-grid");
  if (!grid) return;

  grid.addEventListener("click", (event) => {
    const card = event.target.closest(".cliente-card");
    if (!card) return;
    const idx = Number.parseInt(card.getAttribute("data-cliente-index") || "0", 10);
    if (Number.isFinite(idx)) {
      lightboxCtrl.open(CLIENTES_SATISFECHOS_ITEMS, idx, card, "Galería de clientes satisfechos");
    }
  });
}

function setupAutoHideHeader() {
  const header = document.querySelector(".site-header");
  const dropdown = document.getElementById("productos-dropdown");
  if (!header) return;

  let lastScrollY = window.scrollY || 0;
  let ticking = false;

  function update() {
    ticking = false;
    const currentY = Math.max(0, window.scrollY || 0);
    const menuOpen = dropdown && !dropdown.classList.contains("hidden");
    const delta = currentY - lastScrollY;

    if (menuOpen || currentY <= 72) {
      header.classList.remove("header-hidden");
    } else if (delta > 8) {
      header.classList.add("header-hidden");
    } else if (delta < -6) {
      header.classList.remove("header-hidden");
    }

    lastScrollY = currentY;
  }

  window.addEventListener("scroll", () => {
    if (!ticking) {
      ticking = true;
      window.requestAnimationFrame(update);
    }
  }, { passive: true });

  header.addEventListener("focusin", () => {
    header.classList.remove("header-hidden");
  });
}

setupPhoneCountrySelector();
setupCourierSelector();
setupDeliverySelector();
setupPaymentSelector();
setupWizardNavigation();
const galleryLightbox = createGalleryLightbox();
const productosCtrl = setupProductosMenuAndGallery(galleryLightbox);
setupHeroAndSeals(productosCtrl);
setupClientesLightbox(galleryLightbox);
setupAutoHideHeader();
const footerYearEl = document.getElementById("footer-year");
if (footerYearEl) footerYearEl.textContent = String(new Date().getFullYear());
init();
