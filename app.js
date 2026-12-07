"use strict";
let deferredPrompt = null;

const installButtons = [
  document.getElementById("installBtnWelcome"),
  document.getElementById("installBtnAbout")
];

const isIOS =
  /iphone|ipad|ipod/i.test(navigator.userAgent);

const isStandalone =
  window.matchMedia("(display-mode: standalone)").matches ||
  window.navigator.standalone;

function showInstallButtons(text) {
  installButtons.forEach((btn) => {
    if (!btn) return;

    btn.hidden = false;

    if (text) {
      btn.textContent = text;
    }
  });
}

function hideInstallButtons() {
  installButtons.forEach((btn) => {
    if (btn) {
      btn.hidden = true;
    }
  });
}

window.addEventListener("beforeinstallprompt", (event) => {
  event.preventDefault();
  deferredPrompt = event;

  if (!isIOS && !isStandalone) {
    showInstallButtons("📲 Installer sur votre téléphone");
  }
});

if (isIOS && !isStandalone) {
  showInstallButtons("📲 Installer sur iPhone");
}

installButtons.forEach((btn) => {
  btn?.addEventListener("click", async () => {
    if (isIOS) {
      alert(
        "Pour installer Construction Calculator Pro :\n\n" +
        "1. Touchez le bouton Partager\n" +
        "2. Choisissez 'Sur l'écran d'accueil'\n" +
        "3. Touchez Ajouter"
      );
      return;
    }

    if (!deferredPrompt) return;

    deferredPrompt.prompt();
    await deferredPrompt.userChoice;

    deferredPrompt = null;
    hideInstallButtons();
  });
});
/* =========================================================
   Construction calculator Pro
   Bloc 1/6 — Base, variables, affichage, sauvegarde
========================================================= */

/* Plein écran au démarrage sur téléphone (dans le navigateur).
   Les navigateurs exigent un geste : on le demande au premier toucher. */
(function enableFullscreenOnFirstTouch() {
  const isPhone = window.matchMedia("(pointer: coarse)").matches;
  const root = document.documentElement;

  if (!isPhone || isStandalone || !root.requestFullscreen) return;

  const goFullscreen = () => {
    if (!document.fullscreenElement) {
      root.requestFullscreen({ navigationUI: "hide" }).catch(() => {});
    }
  };

  window.addEventListener("pointerup", goFullscreen, { once: true });
})();

document.addEventListener("DOMContentLoaded", () => {
  const welcomeModal =
  document.getElementById("welcomeModal");

const acceptTerms =
  document.getElementById("acceptTerms");

const declineTerms =
  document.getElementById("declineTerms");

if (!localStorage.getItem("cmp_terms_accepted")) {
  welcomeModal?.classList.add("show");
}

acceptTerms?.addEventListener("click", () => {

  localStorage.setItem(
    "cmp_terms_accepted",
    "true"
  );

  welcomeModal?.classList.remove("show");
});

  declineTerms?.addEventListener("click", () => {

  window.close();

  location.href = "about:blank";
});
  const logoText = document.getElementById("logoText");
  
  const themeBtn = document.getElementById("themeBtn");

const themes = ["light", "default", "emerald","nature","horror","rose"];

let themeIndex = load("cmp_theme_index_v2", 0);

document.body.dataset.theme = themes[themeIndex] || "light";
 updateLogoByTheme(); 
themeBtn?.addEventListener("click", () => {
  themeIndex = (themeIndex + 1) % themes.length;
  save("cmp_theme_index_v2", themeIndex);
  document.body.dataset.theme = themes[themeIndex];
  updateLogoByTheme();
});
  const app = document.getElementById("app");

  const formulaDisplay = document.getElementById("formulaDisplay");
  const subDisplay = document.getElementById("subDisplay");
  const ansDisplay = document.getElementById("ansDisplay");

  const beforeCursor = document.getElementById("displayBeforeCursor");
  const afterCursor = document.getElementById("displayAfterCursor");
  const mainDisplay = document.getElementById("mainDisplay");

  const shiftBtn = document.getElementById("shiftBtn");

  const historyBtn = document.getElementById("historyBtn");
  const closeHistory = document.getElementById("closeHistory");
  const historyPanel = document.getElementById("historyPanel");
  const historyList = document.getElementById("historyList");
  const clearHistory = document.getElementById("clearHistory");
  const exportHistory = document.getElementById("exportHistory");

  const aboutBtn = document.getElementById("aboutBtn");
  const aboutModal = document.getElementById("aboutModal");
  const closeAbout = document.getElementById("closeAbout");
  

  let currentInput = load("cmp_current_input", "0");
  let backupInputOnCrash = "";

  let cursorIndex = load("cmp_cursor_index", currentInput.length);
  if (cursorIndex > currentInput.length) cursorIndex = currentInput.length;
  if (cursorIndex < 0) cursorIndex = 0;

  let isCalculated = false;

  // Arrondi des fractions : 8, 16 (par défaut) ou 32
  let fractionPrecision = [8, 16, 32].includes(load("cmp_fraction_precision", 16))
    ? load("cmp_fraction_precision", 16)
    : 16;
  let isShiftActive = false;
  let isConvActive = false;

  let savedCalculations = load("cmp_history", []);

  let lastResultValue = load("cmp_last_result_value", 0);
  let lastResultDimensions = load("cmp_last_result_dimensions", 0);

  let rafterData = {
    pitch: null,
    rise: null,
    run: null,
    diagonal: null
  };

  

  if ("serviceWorker" in navigator) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  }
function updateLogoByTheme() {
  if (!logoText) return;

  if (document.body.dataset.theme === "horror") {
    logoText.innerHTML = "☠ Not Death CC Pro☠";
  } else {
    logoText.innerHTML = "Construction Calculator Pro";
  }
}
  
  function load(key, fallback) {
    try {
      const value = localStorage.getItem(key);
      return value === null ? fallback : JSON.parse(value);
    } catch {
      return fallback;
    }
  }

  function save(key, value) {
    try {
      localStorage.setItem(key, JSON.stringify(value));
    } catch {}
  }

  function saveState() {
    save("cmp_current_input", currentInput);
    save("cmp_cursor_index", cursorIndex);
    save("cmp_last_result_value", lastResultValue);
    save("cmp_last_result_dimensions", lastResultDimensions);
  }

  function formatNumber(value, decimals = 2) {
    return parseFloat(Number(value).toFixed(decimals)).toString();
  }

  function updateDisplay() {
    if (beforeCursor && afterCursor) {
      if (isCalculated) {
        beforeCursor.textContent = currentInput;
        afterCursor.textContent = "";
      } else {
        beforeCursor.textContent = currentInput.slice(0, cursorIndex);
        afterCursor.textContent = currentInput.slice(cursorIndex);
      }
    } else if (mainDisplay) {
      mainDisplay.textContent = currentInput;
    }

    // Résultat long (toiture, escalier) : plus petit et sur plusieurs lignes
    mainDisplay?.classList.toggle(
      "long-result",
      isCalculated && currentInput.length > 16
    );

    if (ansDisplay) {
      if (lastResultDimensions === 1) {
        ansDisplay.textContent = decimalToImperial(lastResultValue);
      } else {
        ansDisplay.textContent = formatNumber(lastResultValue);
      }
    }

    saveState();
  }

  function autoScrollScreen() {
    setTimeout(() => {
      const cursorNode = document.querySelector(".cursor");
      if (cursorNode) {
        cursorNode.scrollIntoView({
          behavior: "smooth",
          inline: "center",
          block: "nearest"
        });
      }
    }, 30);
  }

  function setFractionPrecision(den) {
    fractionPrecision = den;
    save("cmp_fraction_precision", den);

    // Le résultat affiché suit la nouvelle précision
    if (isCalculated && lastResultDimensions === 1 && parseToInches(currentInput) !== null) {
      currentInput = decimalToImperial(lastResultValue);
      cursorIndex = currentInput.length;
    }

    updatePrecisionKeys();
    updateDisplay();

    if (subDisplay) {
      subDisplay.textContent = `Arrondi des fractions : 1/${den}"`;
    }
  }

  // Met en évidence la précision active au-dessus de Pitch / Rise / Run
  function updatePrecisionKeys() {
    document.querySelectorAll('[data-shift^="prec"]').forEach((key) => {
      key.classList.toggle(
        "precision-active",
        key.dataset.shift === `prec${fractionPrecision}`
      );
    });
  }

  function setShift(active) {
    isShiftActive = active;
    shiftBtn?.classList.toggle("active", active);
    app?.classList.toggle("shift-active", active);
  }

  function setConv(active) {
    isConvActive = active;
    document
      .querySelector('[data-action="conv"]')
      ?.classList.toggle("active", active);
  }

  function setFormula(text) {
    if (formulaDisplay) formulaDisplay.textContent = text;
  }

  function isErrorText(text) {
    return text === "Erreur" || text === "Syntaxe invalide";
  }

  function showError(message) {
    if (!isErrorText(currentInput)) {
      backupInputOnCrash = currentInput;
    }

    currentInput = "Erreur";
    if (subDisplay) subDisplay.textContent = message;
    isCalculated = true;
    updateDisplay();
  }
  /* =========================================================
   Bloc 2/6 — Boutons, SHIFT, Conv, curseur, saisie
========================================================= */

  function insertAtCursor(textToInsert) {
    if (currentInput === "0" && textToInsert !== ".") {
      currentInput = textToInsert;
      cursorIndex = textToInsert.length;
    } else {
      const leftSide = currentInput.slice(0, cursorIndex);
      const rightSide = currentInput.slice(cursorIndex);

      currentInput = leftSide + textToInsert + rightSide;
      cursorIndex = leftSide.length + textToInsert.length;
    }

    isCalculated = false;
    updateDisplay();
    autoScrollScreen();
  }

  function clearAll() {
    currentInput = "0";
    backupInputOnCrash = "";
    cursorIndex = 1;

    isCalculated = false;

    setShift(false);
    setConv(false);

    rafterData = {
      pitch: null,
      rise: null,
      run: null,
      diagonal: null
    };

    if (subDisplay) subDisplay.textContent = "Prêt";
    if (formulaDisplay) formulaDisplay.textContent = "0";

    updateDisplay();
  }

  // Éléments effacés ou sautés d'un seul coup (unités, Ans, parenthèses)
  const TOKENS = [
    " ( ", " ) ",
    "feet²", "feet³", "inch²", "inch³",
    "cm²", "cm³", "m²", "m³", "yd²", "yd³",
    "Ans", "mm", "cm", "yd"
  ];

  // Longueur de l'élément qui se termine juste avant la position pos
  function tokenLengthBefore(text, pos) {
    const left = text.slice(0, pos);

    for (const token of TOKENS) {
      if (left.endsWith(token)) {
        let len = token.length;
        // espace devant l'unité (ex. "120 feet²")
        while (token.trim() === token && left[pos - len - 1] === " ") len++;
        return len;
      }
    }

    return pos > 0 ? 1 : 0;
  }

  // Longueur de l'élément qui commence juste après la position pos
  function tokenLengthAfter(text, pos) {
    let start = pos;
    while (text[start] === " " && !text.startsWith(" ( ", start) && !text.startsWith(" ) ", start)) start++;

    const right = text.slice(start);

    for (const token of TOKENS) {
      if (right.startsWith(token)) {
        return start - pos + token.length;
      }
    }

    return pos < text.length ? 1 : 0;
  }

  function backspace() {
    let leftSide = currentInput.slice(0, cursorIndex);
    const rightSide = currentInput.slice(cursorIndex);

    if (/\u00A0\d+\/$/.test(leftSide)) {
      // 4 1/  =>  4"1   (on annule la fraction, on revient à la saisie d'avant)
      leftSide = leftSide
        .replace(/'0\u00A0(\d+)\/$/, "'$1")
        .replace(/\u00A0(\d+)\/$/, '"$1');
    } else {
      leftSide = leftSide.slice(0, leftSide.length - tokenLengthBefore(leftSide, leftSide.length));
    }

    currentInput = leftSide + rightSide;
    cursorIndex = leftSide.length;

    if (currentInput === "") {
      currentInput = "0";
      cursorIndex = 1;
    }

    isCalculated = false;
    updateDisplay();
    autoScrollScreen();
  }

  function moveCursorLeft() {
    cursorIndex -= tokenLengthBefore(currentInput, cursorIndex);
    if (cursorIndex < 0) cursorIndex = 0;

    isCalculated = false;
    updateDisplay();
    autoScrollScreen();
  }

  function moveCursorRight() {
    cursorIndex += tokenLengthAfter(currentInput, cursorIndex);
    if (cursorIndex > currentInput.length) cursorIndex = currentInput.length;

    isCalculated = false;
    updateDisplay();
    autoScrollScreen();
  }

  // 4 1/8 suivi d'un opérateur => 4 1/8" (on ferme le pouce automatiquement)
  function closeOpenFraction() {
    const leftSide = currentInput.slice(0, cursorIndex);

    if (/\u00A0\d+\/\d+$/.test(leftSide)) {
      currentInput = leftSide + '"' + currentInput.slice(cursorIndex);
      cursorIndex++;
    }
  }

  function insertUnit(unit) {
    const unitMap = {
      ft: "'",
      feet: "'",
      in: '"',
      inch: '"',

      m: "m",
      cm: "cm",
      mm: "mm",
      yds: "yd",

      cm3: "cm³",

      inch2: "inch²",
      po2: "inch²"
    };

    insertAtCursor(unitMap[unit] || unit);
  }

  function insertFractionSymbol() {
    let leftPart = currentInput.slice(0, cursorIndex);
    const rightPart = currentInput.slice(cursorIndex);

    if (/(\d+)"(\d+)$/.test(leftPart)) {
      leftPart = leftPart.replace(/(\d+)"(\d+)$/, "$1\u00A0$2/");
    } else if (/'(\d+)$/.test(leftPart)) {
      leftPart = leftPart.replace(/'(\d+)$/, "'0\u00A0$1/");
    } else if (/(\d+)$/.test(leftPart)) {
      leftPart = leftPart.replace(/(\d+)$/, "$1/");
    } else {
      leftPart += "/";
    }

    currentInput = leftPart + rightPart;
    cursorIndex = leftPart.length;

    isCalculated = false;
    updateDisplay();
    autoScrollScreen();
  }

  shiftBtn?.addEventListener("click", () => {
    setShift(!isShiftActive);
  });

  

  document.querySelectorAll(".key").forEach((button) => {
    button.addEventListener("click", () => handleButton(button));
  });

  function handleButton(button) {
    const action = button.dataset.action || "";
    const value = button.dataset.value ?? null;
    const unit = button.dataset.unit ?? null;
    const shiftFunc = button.dataset.shift ?? null;

    if (
      isErrorText(currentInput) &&
      (action === "left" || action === "right" || action === "backspace")
    ) {
      currentInput = backupInputOnCrash || "0";
      cursorIndex = currentInput.length;
      isCalculated = false;
      updateDisplay();
      return;
    }
if (isConvActive && (unit || action === "fraction")) {
  let targetUnit = unit || "fraction";

  if (isShiftActive && button.dataset.shift) {
    targetUnit = button.dataset.shift;
  }

  executeUnitConversion(targetUnit);
  return;
}

if (isShiftActive && shiftFunc) {
  executeMathShift(shiftFunc);
  return;
}

    if (
      isCalculated &&
      ["+", "-", "×", "÷"].includes(value) &&
      parseToInches(currentInput) !== null
    ) {
      // Continuer le calcul à partir du résultat : 9'2" puis + 1' => Ans + 1'
      currentInput = "Ans";
      cursorIndex = currentInput.length;
      isCalculated = false;
      insertAtCursor(value);
      return;
    }

    if (
      isCalculated &&
      (value || unit || action === "fraction" || action === "ans") &&
      !isConvActive
    ) {
      currentInput = "0";
      cursorIndex = 1;
      isCalculated = false;
    }

    if (action === "left") {
      moveCursorLeft();
      return;
    }

    if (action === "right") {
      moveCursorRight();
      return;
    }

    if (action === "clear") {
      if (isShiftActive) {
        document.getElementById("helpPanel")?.classList.add("open");
        setShift(false);
        return;
      }

      clearAll();
      return;
    }

    if (action === "backspace") {
      backspace();
      return;
    }

    if (action === "conv") {
      setConv(!isConvActive);
      return;
    }

    

    if (
      ["+", "-", "×", "÷", ")"].includes(value) ||
      action === "calculate" ||
      action === "stair"
    ) {
      closeOpenFraction();
    }

    if (action === "calculate") {
      if (isShiftActive) {
        insertAtCursor("Ans");
        setShift(false);
        return;
      }

      backupInputOnCrash = currentInput;
      executeGlobalCalculation();
      return;
    }

    if (action === "stair") {
  if (
    currentInput.startsWith("Rise:") &&
    rafterData.rise &&
    rafterData.run
  ) {
    calculateStairFromRoofData();
  } else {
    executeGlobalCalculation();
    calculateStairMaster();
  }

  return;
    }
    if (["pitch", "rise", "run", "diag", "hip"].includes(action)) {
      const typeMap = {
        pitch: "pitch",
        rise: "rise",
        run: "run",
        diag: "diagonal",
        hip: "hipv"
      };

      handleTrigCalculations(typeMap[action]);
      return;
    }

    if (action === "sqrt") {
      executeDirectMath("sqrt");
      return;
    }

    if (action === "ans") {
      insertAtCursor("Ans");
      return;
    }

    if (action === "fraction") {
      insertFractionSymbol();
      return;
    }

    if (value !== null) {
      if (value === "(" || value === ")") {
        insertAtCursor(` ${value} `);
      } else {
        insertAtCursor(value);
      }

      return;
    }

    if (unit !== null) {
      insertUnit(unit);
      return;
    }

    updateDisplay();
  }
  /* =========================================================
   Bloc 3/6 — Fractions, conversions, unités
========================================================= */

  function normalizeUnitName(unit) {
    const map = {
      ft: "feet",
      feet: "feet",

      in: "inch",
      inch: "inch",

      yds: "yds",

      feet2: "feet2",
      feet3: "feet3",

      pi2: "feet2",
      pi3: "feet3",

      po2: "inch2",
      po3: "inch3",

      inch2: "inch2",
      inch3: "inch3",

      m2: "m2",
      cm2: "cm2",
      m3: "m3",
      cm3: "cm3"
    };

    return map[unit] || unit;
  }

  function isArea(text) {
    return /feet²|feet2|pi²|pi2|inch²|inch2|po²|po2|m²|m2|cm²|cm2|yd²|yd2/i.test(text);
  }

  function isVolume(text) {
    return /feet³|feet3|pi³|pi3|inch³|inch3|po³|po3|m³|m3|cm³|cm3|yd³|yd3/i.test(text);
  }

  function parseToInches(inputStr) {
    const text = String(inputStr).trim();

    if (!text) return 0;

    const expr = convertExpressionUnits(text);

    if (!/^[0-9+\-*/().\s]+$/.test(expr)) {
      return null;
    }

    try {
      const result = Function(`"use strict"; return (${expr})`)();
      return typeof result === "number" && isFinite(result) ? result : null;
    } catch {
      return null;
    }
  }

  function decimalToImperial(totalInches, forceFeet = false) {
    if (isNaN(totalInches) || !isFinite(totalInches)) {
      return '0"';
    }

    const sign = totalInches < 0 ? "-" : "";

    totalInches = Math.abs(totalInches);

    let feet = Math.floor(totalInches / 12);
    let remainingInches = totalInches % 12;
    let wholeInches = Math.floor(remainingInches);
    const den16 = fractionPrecision;
    let sixteenths = Math.round((remainingInches - wholeInches) * den16);

    if (sixteenths === den16) {
      wholeInches += 1;
      sixteenths = 0;
    }

    if (wholeInches === 12) {
      feet += 1;
      wholeInches = 0;
    }

    const feetStr = feet > 0 || forceFeet ? `${feet}'` : "";

    if (sixteenths === 0) {
      if (feet === 0 && wholeInches === 0 && !forceFeet) {
        return `${sign}0"`;
      }

      return `${sign}${feetStr}${wholeInches}"`.trim();
    }

    const gcd = (a, b) => (b ? gcd(b, a % b) : a);
    const commonDivisor = gcd(sixteenths, den16);

    const num = sixteenths / commonDivisor;
    const den = den16 / commonDivisor;

    if (wholeInches === 0 && (feet > 0 || forceFeet)) {
      return `${sign}${feetStr}0\u00A0${num}/${den}"`;
    }

    if (wholeInches === 0) {
      return `${sign}${num}/${den}"`;
    }

    return `${sign}${feetStr}${wholeInches}\u00A0${num}/${den}"`;
  }

  function executeUnitConversion(targetUnit) {
    const rawInput = currentInput.trim();

    if (!rawInput) return;

    const canonicalTarget = normalizeUnitName(targetUnit);

    const targetLabel = {
      feet: "pieds", inch: "pouces", yds: "yd", m: "m", cm: "cm", mm: "mm",
      feet2: "feet²", inch2: "inch²", m2: "m²", cm2: "cm²",
      feet3: "feet³", inch3: "inch³", m3: "m³", cm3: "cm³",
      fraction: "fraction"
    }[canonicalTarget] || canonicalTarget;

    setFormula(`${rawInput} → ${targetLabel}`);

    if (canonicalTarget === "fraction") {
      const totalInches = parseToInches(rawInput);

      if (totalInches !== null && !isNaN(totalInches)) {
        currentInput = decimalToImperial(totalInches);
        lastResultValue = totalInches;
        lastResultDimensions = 1;

        if (subDisplay) {
          subDisplay.textContent = `${formatNumber(totalInches * 2.54)} cm`;
        }
      }

      setConv(false);
      setShift(false);

      isCalculated = true;
      cursorIndex = currentInput.length;

      updateDisplay();
      return;
    }

    let converted = "";
    let metricEquivalent = "";

    if (
      ["feet3", "cm3", "m3", "inch3"].includes(canonicalTarget) ||
      isVolume(rawInput)
    ) {
      const valueInIn3 = parseToInches(rawInput);

      if (valueInIn3 === null || isNaN(valueInIn3)) {
        showError("Erreur conversion volume");
        return;
      }

      lastResultValue = valueInIn3;
      lastResultDimensions = 3;

      switch (canonicalTarget) {
        case "feet3":
          converted = formatNumber(valueInIn3 / 1728) + " feet³";
          metricEquivalent = formatNumber(valueInIn3 / 61023.744) + " m³";
          break;

        case "m3":
          converted = formatNumber(valueInIn3 / 61023.744) + " m³";
          metricEquivalent = formatNumber(valueInIn3 / 1728) + " feet³";
          break;

        case "cm3":
          converted = formatNumber(valueInIn3 * 16.387064) + " cm³";
          metricEquivalent = formatNumber(valueInIn3 / 1728) + " feet³";
          break;

        case "inch3":
          converted = formatNumber(valueInIn3) + " inch³";
          metricEquivalent = formatNumber(valueInIn3 / 1728) + " feet³";
          break;
      }
    } else if (
      ["feet2", "m2", "cm2", "inch2"].includes(canonicalTarget) ||
      isArea(rawInput)
    ) {
      const valueInIn2 = parseToInches(rawInput);

      if (valueInIn2 === null || isNaN(valueInIn2)) {
        showError("Erreur conversion surface");
        return;
      }

      lastResultValue = valueInIn2;
      lastResultDimensions = 2;

      switch (canonicalTarget) {
        case "feet2":
          converted = formatNumber(valueInIn2 / 144) + " feet²";
          metricEquivalent = formatNumber(valueInIn2 / 1550.0031) + " m²";
          break;

        case "m2":
          converted = formatNumber(valueInIn2 / 1550.0031) + " m²";
          metricEquivalent = formatNumber(valueInIn2 / 144) + " feet²";
          break;

        case "cm2":
          converted = formatNumber(valueInIn2 * 6.4516) + " cm²";
          metricEquivalent = formatNumber(valueInIn2 / 144) + " feet²";
          break;

        case "inch2":
          converted = formatNumber(valueInIn2) + " inch²";
          metricEquivalent = formatNumber(valueInIn2 / 144) + " feet²";
          break;
      }
    } else {
      const valInInches = parseToInches(rawInput);

      if (valInInches === null || isNaN(valInInches)) {
        showError("Erreur conversion longueur");
        return;
      }

      lastResultValue = valInInches;
      lastResultDimensions = 1;

      switch (canonicalTarget) {
        case "m":
          converted = formatNumber(valInInches * 0.0254) + "m";
          metricEquivalent = converted;
          break;

        case "cm":
          converted = formatNumber(valInInches * 2.54) + "cm";
          metricEquivalent = converted;
          break;

        case "mm":
          converted = (valInInches * 25.4).toFixed(0) + "mm";
          metricEquivalent = converted;
          break;

        case "feet":
          converted = decimalToImperial(valInInches, true);
          metricEquivalent = formatNumber(valInInches * 2.54) + " cm";
          break;

        case "inch":
          converted = formatNumber(valInInches) + '"';
          metricEquivalent = formatNumber(valInInches * 2.54) + " cm";
          break;

        case "yds":
          converted = formatNumber(valInInches / 36) + " yd";
          metricEquivalent = formatNumber(valInInches * 2.54) + " cm";
          break;
      }
    }

    if (!converted) {
      showError("Conversion non disponible");
      return;
    }

    currentInput = converted;

    if (subDisplay) {
      subDisplay.textContent = metricEquivalent;
    }

    setConv(false);
    setShift(false);

    isCalculated = true;
    cursorIndex = currentInput.length;

    updateDisplay();
  }
  /* =========================================================
   Bloc 4/6 — Moteur de calcul principal
========================================================= */

  function getTokenDimension(token) {
    if (/feet³|feet3|inch³|inch3|m³|m3|cm³|cm3|yd³|yd3/i.test(token)) return 3;
    if (/feet²|feet2|inch²|inch2|m²|m2|cm²|cm2|yd²|yd2/i.test(token)) return 2;
    if (/Ans/i.test(token)) return lastResultDimensions;
    if (/[m'"\u2011\u00A0]|yd/i.test(token)) return 1;
    return 0;
  }

  // Retourne 0 (nombre), 1 (longueur), 2 (surface) ou 3 (volume).
  // Lance une erreur si on additionne/soustrait des dimensions différentes.
  function computeDimensions(text) {
    const tokens = text
      .split(/([×÷+\-()])/)
      .map((t) => t.trim())
      .filter((t) => t !== "");

    let i = 0;

    function expr() {
      let dim = term();

      while (tokens[i] === "+" || tokens[i] === "-") {
        i++;
        const right = term();

        if (dim !== 0 && right !== 0 && dim !== right) {
          throw new Error("dimensions");
        }

        dim = dim || right;
      }

      return dim;
    }

    function term() {
      let dim = factor();

      while (tokens[i] === "×" || tokens[i] === "÷") {
        const op = tokens[i++];
        const right = factor();
        dim = op === "×" ? dim + right : Math.max(0, dim - right);
      }

      return dim;
    }

    function factor() {
      const token = tokens[i];

      if (token === undefined) return 0;

      if (token === "-" || token === "+") {
        i++;
        return factor();
      }

      if (token === "(") {
        i++;
        const dim = expr();
        if (tokens[i] === ")") i++;
        return dim;
      }

      i++;
      return token === ")" ? 0 : getTokenDimension(token);
    }

    return Math.min(expr(), 3);
  }

function executeGlobalCalculation() {
  try {
    if (!currentInput || currentInput === "0") return;

    const originalInput = currentInput
      .replace(/x/gi, "×")
      .replace(/\*/g, "×")
      .replace(/pi²/gi, "feet²")
      .replace(/pi³/gi, "feet³")
      .replace(/po²/gi, "inch²")
      .replace(/po³/gi, "inch³");

    if (formulaDisplay) {
      formulaDisplay.textContent = originalInput;
    }

    let totalDimensions;

    try {
      totalDimensions = computeDimensions(originalInput);
    } catch {
      totalDimensions = null;
    }

    if (totalDimensions === null) {

  currentInput = "Erreur";

  if (subDisplay) {
    subDisplay.textContent =
      "Dimensions incompatibles";
  }

  isCalculated = true;
  updateDisplay();
  return;
    }
    const parsedExpr = convertExpressionUnits(originalInput);

    if (!/^[0-9+\-*/().\s]+$/.test(parsedExpr)) {
      throw new Error("expression invalide");
    }

    const resultInInches = Function(`"use strict"; return (${parsedExpr})`)();

    if (!isFinite(resultInInches)) {
      throw new Error("résultat invalide");
    }

    lastResultValue = resultInInches;
    lastResultDimensions = totalDimensions;

    if (totalDimensions === 0) {
      currentInput = formatNumber(resultInInches);
      lastResultValue = resultInInches;
      lastResultDimensions = 0;

      if (subDisplay) {
        subDisplay.textContent = "";
      }

      addHistoryItem(originalInput, currentInput);
      finishCalculation();
      return;
    }

    let finalMainResult = "";
    let finalSubResult = "";

    if (totalDimensions >= 3) {
      finalMainResult = formatNumber(resultInInches / 1728) + " feet³";
      finalSubResult = formatNumber(resultInInches / 61023.744) + " m³";
      lastResultDimensions = 3;
    } else if (totalDimensions === 2) {
      finalMainResult = formatNumber(resultInInches / 144) + " feet²";
      finalSubResult = formatNumber(resultInInches / 1550.0031) + " m²";
      lastResultDimensions = 2;
    } else {
      finalMainResult = decimalToImperial(resultInInches);
      finalSubResult = formatNumber(resultInInches * 2.54) + " cm";
      lastResultDimensions = 1;
    }

    currentInput = finalMainResult;

    if (subDisplay) {
      subDisplay.textContent = finalSubResult;
    }

    addHistoryItem(originalInput, `${finalMainResult} [${finalSubResult}]`);
    finishCalculation();
  } catch {
    currentInput = "Syntaxe invalide";

    if (subDisplay) {
      subDisplay.textContent = "◄ ou ► pour éditer";
    }

    isCalculated = true;
    updateDisplay();
  }
}
  function convertExpressionUnits(expression) {
  const ansValue = `(${Number(lastResultValue).toFixed(10)})`;
  const NUM = "(\\d+(?:\\.\\d+)?)";

  let expr = expression
    .replace(/×/g, "*")
    .replace(/÷/g, "/")
    .replace(
      /Ans\s*(feet²|feet2|pi²|pi2|inch²|inch2|po²|po2|m²|cm²|feet³|feet3|pi³|pi3|inch³|inch3|po³|po3|m³|cm³)/gi,
      "Ans"
    )
    .replace(/Ans/g, ansValue)

    .replace(/feet³|feet3|pi³|pi3/gi, "*1728")
    .replace(/inch³|inch3|po³|po3/gi, "")
    .replace(/cm³|cm3/gi, "*0.061023744")
    .replace(/m³|m3/gi, "*61023.744")

    .replace(/feet²|feet2|pi²|pi2/gi, "*144")
    .replace(/inch²|inch2|po²|po2/gi, "")
    .replace(/cm²|cm2/gi, "*0.15500031")
    .replace(/m²|m2/gi, "*1550.0031")
    .replace(/yd²|yd2/gi, "*1296")
    .replace(/yd³|yd3/gi, "*46656");

  expr = expr
    .replace(/(\d+(?:\.\d+)?)\s*mm/gi, "($1/25.4)")
    .replace(/(\d+(?:\.\d+)?)\s*cm(?!²|³)/gi, "($1/2.54)")
    .replace(/(\d+(?:\.\d+)?)\s*m(?!m|²|³)/gi, "($1*39.3700787)")
    .replace(/(\d+(?:\.\d+)?)\s*yd/gi, "($1*36)");

  expr = expr
    // Fractions : 4 1/8"  5'2 1/2"  5'0 3/8"  (le " final est facultatif)
    .replace(/(\d+)'0\u00A0(\d+)\/(\d+)"?/g, "($1*12+$2/$3)")
    .replace(/(\d+)'(\d+)\u00A0(\d+)\/(\d+)"?/g, "($1*12+$2+$3/$4)")
    .replace(/(\d+)\u00A0(\d+)\/(\d+)"?/g, "($1+$2/$3)")
    // Anciens formats (historique) : 4\u20111/8 et 4-1/8"
    .replace(/(\d+)'0"\u2011(\d+)\/(\d+)"?/g, "($1*12+$2/$3)")
    .replace(/(\d+)'(\d+)\u2011(\d+)\/(\d+)"?/g, "($1*12+$2+$3/$4)")
    .replace(/(\d+)\u2011(\d+)\/(\d+)"?/g, "($1+$2/$3)")
    // Fractions affichées dans les résultats (ex. 9'2-1/2")
    .replace(/(\d+)'0"-(\d+)\/(\d+)"/g, "($1*12+$2/$3)")
    .replace(/(\d+)'(\d+)-(\d+)\/(\d+)"/g, "($1*12+$2+$3/$4)")
    .replace(/(\d+)-(\d+)\/(\d+)"/g, "($1+$2/$3)")
    .replace(/(\d+)\/(\d+)"/g, "($1/$2)")
    .replace(new RegExp(NUM + "'\\s*" + NUM + '"', "g"), "($1*12+$2)")
    .replace(new RegExp(NUM + "'", "g"), "($1*12)")
    .replace(new RegExp(NUM + '"', "g"), "$1");

  return expr;
  }

  function finishCalculation() {
    isCalculated = true;
    cursorIndex = currentInput.length;

    updateDisplay();
    autoScrollScreen();
  }

  function executeDirectMath(type) {
  const val = parseToInches(currentInput);
  const oldDisplay = currentInput;

  const hasUnits =
    /[m'"’]|feet²|feet3|inch²|inch3|cm³|m³/i.test(oldDisplay);

  if (val === null || isNaN(val)) {
    showError("Valeur invalide");
    return;
  }

  if (type === "sqrt") {
  setFormula(`√(${oldDisplay})`);

  if (val < 0) {
    showError("Racine impossible");
    return;
  }

  const original = currentInput
  .toLowerCase()
  .replace(/³/g, "3")
  .replace(/²/g, "2");

let res;

  // Volume -> surface équivalente
  // Exemple : 64 feet³ -> 16 feet²
  if (
    original.includes("feet³") ||
    original.includes("feet3") ||
    original.includes("inch³") ||
    original.includes("inch3") ||
    original.includes("m³") ||
    original.includes("m3") ||
    original.includes("cm3")
  ) {
    const areaInInches2 = Math.pow(val, 2 / 3);

    if (!original.includes("cm3") && original.includes("m3")) {
      currentInput = formatNumber(areaInInches2 / 1550.0031) + " m²";
      if (subDisplay) {
        subDisplay.textContent =
          formatNumber(areaInInches2 / 144) + " feet²";
      }
    } else if (original.includes("cm3")) {
  const cm3Value = val * 16.387064;
  const cm2Result = Math.pow(cm3Value, 2 / 3);

  currentInput = formatNumber(cm2Result) + " cm²";

  if (subDisplay) {
    subDisplay.textContent =
      formatNumber(cm2Result / 6.4516) + " inch²";
  }

  lastResultValue = cm2Result / 6.4516;
  lastResultDimensions = 2;
  finishCalculation();
  return;
} else if (original.includes("inch³") || original.includes("inch3")) {
      currentInput = formatNumber(areaInInches2) + " inch²";
      if (subDisplay) {
        subDisplay.textContent =
          formatNumber(areaInInches2 / 144) + " feet²";
      }
    } else {
      currentInput = formatNumber(areaInInches2 / 144) + " feet²";
      if (subDisplay) {
        subDisplay.textContent =
          formatNumber(areaInInches2 / 1550.0031) + " m²";
      }
    }

    lastResultValue = areaInInches2;
    lastResultDimensions = 2;
    finishCalculation();
    return;
  }

  // Surface -> longueur
  if (
    original.includes("feet²") ||
    original.includes("feet2") ||
    original.includes("inch²") ||
    original.includes("inch2") ||
    original.includes("m²") ||
    original.includes("m2") ||
    original.includes("cm²") ||
    original.includes("cm2")
  ) {
    res = Math.sqrt(val);
    currentInput = decimalToImperial(res);

    if (subDisplay) {
      subDisplay.textContent = formatNumber(res * 2.54) + " cm";
    }

    lastResultValue = res;
    lastResultDimensions = 1;
    finishCalculation();
    return;
  }

  // Longueur ou nombre simple
  res = Math.sqrt(val);

  currentInput = hasUnits
    ? decimalToImperial(res)
    : formatNumber(res);

  if (subDisplay) {
    subDisplay.textContent = `√(${oldDisplay})`;
  }

  lastResultValue = res;
  lastResultDimensions = hasUnits ? 1 : 0;

  finishCalculation();
  return;
}

  if (type === "cbrt") {
    setFormula(`³√(${oldDisplay})`);

    if (isVolume(currentInput)) {
      // Volume -> arête du cube (longueur)
      const res = Math.cbrt(val);

      currentInput = decimalToImperial(res);

      if (subDisplay) {
        subDisplay.textContent = formatNumber(res * 2.54) + " cm";
      }

      lastResultValue = res;
      lastResultDimensions = 1;
    } else {
      const res = Math.cbrt(val);

      currentInput = hasUnits ? decimalToImperial(res) : formatNumber(res);

      if (subDisplay) {
        subDisplay.textContent = `³√(${oldDisplay})`;
      }

      lastResultValue = res;
      lastResultDimensions = hasUnits ? 1 : 0;
    }

    finishCalculation();
    return;
  }
}

  function executeMathShift(func) {
    const val = parseToInches(currentInput);

    const insertsUnit = ["m2", "cm2", "m3", "feet2", "pi2", "feet3", "pi3", "inch3", "po3"].includes(func);

    if (insertsUnit && isCalculated) {
      currentInput = "0";
      cursorIndex = 1;
      isCalculated = false;
    }

    if (func === "cbrt") {
      executeDirectMath("cbrt");
    } else if (func === "m2") {
      insertAtCursor("m²");
    } else if (func === "cm2") {
      insertAtCursor("cm²");
    } else if (func === "m3") {
      insertAtCursor("m³");
    } else if (func === "feet2" || func === "pi2") {
      insertAtCursor("feet²");
    } else if (func === "feet3" || func === "pi3") {
      insertAtCursor("feet³");
    } else if (func === "inch3" || func === "po3") {
      insertAtCursor("inch³");
    } else if (func === "prec8" || func === "prec16" || func === "prec32") {
      setFractionPrecision(Number(func.slice(4)));
    } else if (func === "help") {

  const helpModal =
    document.getElementById("helpModal");

  helpModal?.classList.add("show");

  const helpContent = helpModal?.querySelector(".modal-content");
  if (helpContent) helpContent.scrollTop = 0;
    } else if (func === "pow2") {
      if (val !== null && !isNaN(val)) {
        const res = val * val;

        currentInput = formatNumber(res / 144) + " feet²";

        if (subDisplay) {
          subDisplay.textContent = formatNumber(res / 1550.0031) + " m²";
        }

        lastResultValue = res;
        lastResultDimensions = 2;

        finishCalculation();
      }
    }

    setShift(false);
  }
  /* =========================================================
   Bloc 5/6 — Stair Master, Roof Master, Hip/V
========================================================= */

  function calculateStairMaster() {
    const totalHeightInches = parseToInches(currentInput);

    if (!totalHeightInches || totalHeightInches <= 0) {
      currentInput = "H. Totale ?";
      updateDisplay();
      return;
    }

    const targetRiser = 7.25;

    const risers = Math.round(totalHeightInches / targetRiser) || 1;
    const riserHt = totalHeightInches / risers;

    const treads = risers - 1;

    let treadW = 24.5 - 2 * riserHt;

    if (treadW < 9.5) {
      treadW = 9.5;
    }

    const run = treads * treadW;

    const limon = Math.sqrt(
      Math.pow(run, 2) +
      Math.pow(totalHeightInches - riserHt, 2)
    );

    const originalFormulaReport =
      `Stair H.Totale: ${decimalToImperial(totalHeightInches)}`;

    setFormula(`Stair · Hauteur ${decimalToImperial(totalHeightInches)}`);

    currentInput =
      `${risers}R à ${decimalToImperial(riserHt)} | G: ${decimalToImperial(treadW)}`;

    if (subDisplay) {
      subDisplay.textContent =
        `Limon: ${decimalToImperial(limon)} | Recul Tot: ${decimalToImperial(run)}`;
    }

    addHistoryItem(
      originalFormulaReport,
      `${currentInput} [${subDisplay?.textContent || ""}]`
    );

    isCalculated = true;
    cursorIndex = currentInput.length;

    updateDisplay();
    autoScrollScreen();
  }

function calculateStairFromRoofData() {
  const totalHeightInches = rafterData.rise;
  const maxRunInches = rafterData.run;

  if (!totalHeightInches || !maxRunInches) {
    showError("Rise et Run requis");
    return;
  }

  const MM_PER_INCH = 25.4;

  // Mode par défaut : escalier privé résidentiel Québec / CNB
  const CODE = {
    name: "Escalier privé résidentiel",
    riserMin: 125 / MM_PER_INCH,
    riserMax: 200 / MM_PER_INCH,
    treadMin: 210 / MM_PER_INCH,
treadMax: 355 / MM_PER_INCH,
    comfortMin: 23.5,
    comfortMax: 25.5
  };

  if (totalHeightInches < CODE.riserMin) {
    currentInput = "Données incohérentes";
    if (subDisplay) {
      subDisplay.textContent =
        `Hauteur totale trop faible : ${decimalToImperial(totalHeightInches)} < contremarche min ${decimalToImperial(CODE.riserMin)}`;
    }
    isCalculated = true;
    updateDisplay();
    return;
  }

  if (maxRunInches < CODE.treadMin) {
    currentInput = "Course insuffisante";
    if (subDisplay) {
      subDisplay.textContent =
        `Run disponible ${decimalToImperial(maxRunInches)} < giron min ${decimalToImperial(CODE.treadMin)}`;
    }
    isCalculated = true;
    updateDisplay();
    return;
  }

  let best = null;

  const minRisers = Math.ceil(totalHeightInches / CODE.riserMax);
  const maxRisers = Math.floor(totalHeightInches / CODE.riserMin);

  if (minRisers > maxRisers) {
    currentInput = "Aucune solution";
    if (subDisplay) {
      subDisplay.textContent =
        "Impossible de respecter les hauteurs de contremarche permises.";
    }
    isCalculated = true;
    updateDisplay();
    return;
  }

  for (let risers = minRisers; risers <= maxRisers; risers++) {
    const riserHt = totalHeightInches / risers;
    const treads = risers - 1;

    if (treads <= 0) continue;

    const maxPossibleTread = maxRunInches / treads;

    if (maxPossibleTread < CODE.treadMin) {
      continue;
    }

  const treadW = maxRunInches / treads;
const totalRun = maxRunInches;

    
    const comfort = 2 * riserHt + treadW;

    const isCodeOk =
      riserHt >= CODE.riserMin &&
      riserHt <= CODE.riserMax &&
      treadW >= CODE.treadMin &&
      treadW <= CODE.treadMax &&
      totalRun <= maxRunInches;

    if (!isCodeOk) continue;

    const comfortPenalty =
      comfort < CODE.comfortMin
        ? CODE.comfortMin - comfort
        : comfort > CODE.comfortMax
          ? comfort - CODE.comfortMax
          : 0;

    const score =
      Math.abs(riserHt - 7.25) * 2 +
      Math.abs(treadW - 10.5) +
      comfortPenalty * 3 +
      Math.abs(maxRunInches - totalRun) * 0.02;

    if (!best || score < best.score) {
      best = {
        risers,
        treads,
        riserHt,
        treadW,
        totalRun,
        comfort,
        score
      };
    }
  }

  if (!best) {

    let closest = null;

    for (let risers = 3; risers <= 25; risers++) {

        const riserHt = totalHeightInches / risers;
        const treads = risers - 1;

        if (treads <= 0) continue;

        const treadW = maxRunInches / treads;

        const comfort = 2 * riserHt + treadW;

        const score =
            Math.abs(riserHt - 7.25) +
            Math.abs(treadW - 10.5);

        if (!closest || score < closest.score) {

            closest = {
                risers,
                treads,
                riserHt,
                treadW,
                totalRun: maxRunInches,
                comfort,
                score
            };
        }
    }

    best = closest;

    best.notIdeal = true;
  }
  const limon = Math.sqrt(
    Math.pow(best.totalRun, 2) +
    Math.pow(totalHeightInches, 2)
  );

  const comfortOk =
    best.comfort >= CODE.comfortMin &&
    best.comfort <= CODE.comfortMax;

  let normText = "";

if (best.notIdeal) {

    normText =
      "⚠️ Escalier réalisable mais hors recommandations idéales";

} else if (comfortOk) {

    normText =
      "✅ Conforme CNB/QC privé";

} else {

    normText =
      "✅ Conforme dimensions | ⚠️ confort à vérifier";
}

  setFormula(`Stair · Rise ${decimalToImperial(totalHeightInches)} · Run ${decimalToImperial(maxRunInches)}`);

  currentInput =
    `${best.risers}R à ${decimalToImperial(best.riserHt)} | ` +
    `G: ${decimalToImperial(best.treadW)}`;

  if (subDisplay) {
    subDisplay.textContent =
      `Rise: ${decimalToImperial(totalHeightInches)} | ` +
      `Run: ${decimalToImperial(best.totalRun)} | ` +
      `Limon: ${decimalToImperial(limon)} | ${normText}`;
  }

  addHistoryItem(
    `Stair depuis toiture | Rise: ${decimalToImperial(totalHeightInches)} | Run max: ${decimalToImperial(maxRunInches)}`,
    `${currentInput} [${subDisplay?.textContent || ""}]`
  );

  lastResultValue = limon;
  lastResultDimensions = 1;

  isCalculated = true;
  cursorIndex = currentInput.length;

  updateDisplay();
  autoScrollScreen();
}
  
  function handleTrigCalculations(type) {
    const val = parseToInches(currentInput);

    if (type === "hipv") {
      if (rafterData.run && rafterData.pitch) {
        const diagStandard = Math.sqrt(
          Math.pow(rafterData.run, 2) +
          Math.pow((rafterData.pitch / 12) * rafterData.run, 2)
        );

        const lengthHip = Math.sqrt(
          Math.pow(diagStandard, 2) +
          Math.pow(rafterData.run, 2)
        );

        const oldInputLog =
          `Calcul Hip/V (Pitch: ${rafterData.pitch}, Run: ${decimalToImperial(rafterData.run)})`;

        currentInput = decimalToImperial(lengthHip);
        setFormula(`Hip/V · Pitch ${formatNumber(rafterData.pitch, 2)} · Run ${decimalToImperial(rafterData.run)}`);

        if (subDisplay) {
          subDisplay.textContent =
            `Arêtier/Noue | Métrique: ${formatNumber(lengthHip * 2.54)} cm`;
        }

        addHistoryItem(
          oldInputLog,
          `${currentInput} [${subDisplay?.textContent || ""}]`
        );

        isCalculated = true;
        cursorIndex = currentInput.length;

        lastResultValue = lengthHip;
        lastResultDimensions = 1;

        updateDisplay();
        return;
      }

      if (subDisplay) {
        subDisplay.textContent = "Manque Pitch & Run";
      }

      return;
    }

    const triangleSolved = Object.values(rafterData).every((v) => v !== null);

    if (triangleSolved) {
      // Un triangle est déjà résolu : on recommence avec la nouvelle valeur
      // (on garde la pente si on entre une nouvelle longueur)
      rafterData = {
        pitch: type === "pitch" ? null : rafterData.pitch,
        rise: null,
        run: null,
        diagonal: null
      };
    }

    if (type !== "pitch" && (val === null || isNaN(val) || val <= 0)) {
      if (subDisplay) {
        subDisplay.textContent = `Entrez une longueur avant ${type.toUpperCase()}`;
      }
      return;
    }

    if (type === "pitch") {
      rafterData.pitch =
        val === null || isNaN(val) || val <= 0 ? 4 : val;

      if (subDisplay) {
        subDisplay.textContent =
          `Pitch enregistré: ${rafterData.pitch}" / 12"`;
      }
    } else {
      rafterData[type] = val;

      if (subDisplay) {
        subDisplay.textContent =
          `${type.toUpperCase()} enregistré: ${decimalToImperial(val)}`;
      }
    }

    solveRafterTriangle();

    if (!isCalculated) {
      currentInput = "0";
      cursorIndex = 1;
    }

    updateDisplay();
  }

  function solveRafterTriangle() {
    const p = rafterData.pitch;
    const rise = rafterData.rise;
    const run = rafterData.run;
    const diag = rafterData.diagonal;

    if (
      run !== null &&
      rise !== null &&
      diag === null &&
      p === null
    ) {
      rafterData.diagonal =
        Math.sqrt(Math.pow(run, 2) + Math.pow(rise, 2));

      rafterData.pitch =
        (rise / run) * 12;

      printTrigResult(
        "diagonal",
        `Run:${decimalToImperial(run)}|Rise:${decimalToImperial(rise)}`
      );
    }

    else if (
      rise !== null &&
      p !== null &&
      run === null &&
      diag === null
    ) {
      rafterData.run =
        (rise / p) * 12;

      rafterData.diagonal =
        Math.sqrt(Math.pow(rise, 2) + Math.pow(rafterData.run, 2));

      printTrigResult(
        "diagonal",
        `Pitch:${p}"|Rise:${decimalToImperial(rise)}`
      );
    }

    else if (
      rise !== null &&
      diag !== null &&
      run === null &&
      p === null
    ) {
      if (diag > rise) {
        rafterData.run =
          Math.sqrt(Math.pow(diag, 2) - Math.pow(rise, 2));

        rafterData.pitch =
          (rise / rafterData.run) * 12;

        printTrigResult(
          "diagonal",
          `Rise:${decimalToImperial(rise)}|Diag:${decimalToImperial(diag)}`
        );
      } else if (subDisplay) {
        subDisplay.textContent = "Erreur: Diag doit être > Rise";
      }
    }

    else if (
      run !== null &&
      diag !== null &&
      rise === null &&
      p === null
    ) {
      if (diag > run) {
        rafterData.rise =
          Math.sqrt(Math.pow(diag, 2) - Math.pow(run, 2));

        rafterData.pitch =
          (rafterData.rise / run) * 12;

        printTrigResult(
          "diagonal",
          `Run:${decimalToImperial(run)}|Diag:${decimalToImperial(diag)}`
        );
      } else if (subDisplay) {
        subDisplay.textContent = "Erreur: Diag doit être > Run";
      }
    }

    else if (
      run !== null &&
      p !== null &&
      rise === null &&
      diag === null
    ) {
      rafterData.rise =
        (p / 12) * run;

      rafterData.diagonal =
        Math.sqrt(Math.pow(rafterData.rise, 2) + Math.pow(run, 2));

      printTrigResult(
        "diagonal",
        `Pitch:${p}"|Run:${decimalToImperial(run)}`
      );
    }

    else if (
      p !== null &&
      diag !== null &&
      run === null &&
      rise === null
    ) {
      const pitchFactor =
        1 + Math.pow(p / 12, 2);

      rafterData.run =
        Math.sqrt(Math.pow(diag, 2) / pitchFactor);

      rafterData.rise =
        (p / 12) * rafterData.run;

      printTrigResult(
        "diagonal",
        `Pitch:${p}"|Diag:${decimalToImperial(diag)}`
      );
    }
  }

  function printTrigResult(target, mathContext) {
  const rise = rafterData.rise || 0;
  const run = rafterData.run || 0;
  const diag = rafterData.diagonal || 0;
  const pitch = rafterData.pitch || 0;

  currentInput =
    `Rise: ${decimalToImperial(rise)} | ` +
    `Run: ${decimalToImperial(run)} | ` +
    `Diag: ${decimalToImperial(diag)} | ` +
    `Pitch: ${formatNumber(pitch)}`;

  if (subDisplay) {
    subDisplay.textContent =
      `R: ${formatNumber(rise * 2.54)} cm | ` +
      `Run: ${formatNumber(run * 2.54)} cm | ` +
      `Diag: ${formatNumber(diag * 2.54)} cm`;
  }

  setFormula(mathContext.replace(/\|/g, " · "));

  addHistoryItem(
    `Trig (${mathContext})`,
    `${currentInput} [${subDisplay?.textContent || ""}]`
  );

  isCalculated = true;
  cursorIndex = currentInput.length;

  lastResultValue = diag;
  lastResultDimensions = 1;
}
  /* =========================================================
   Bloc 6/6 — Historique, À propos, export, fin
========================================================= */

  function addHistoryItem(exp, res) {
    savedCalculations.unshift({
      exp,
      res,
      date: new Date().toLocaleString("fr-CA")
    });

    savedCalculations = savedCalculations.slice(0, 100);

    save("cmp_history", savedCalculations);

    renderHistory();
  }

  function renderHistory() {
  if (!historyList) return;

  historyList.innerHTML = "";

  if (savedCalculations.length === 0) {
    historyList.innerHTML =
      `<p style="text-align:center;color:#aaa;">Aucun calcul enregistré</p>`;
    return;
  }

  savedCalculations.forEach((item) => {
    const div = document.createElement("div");
    div.className = "history-item";

    div.innerHTML = `
      <small style="color:#aaa;">${item.date || ""}</small>
      <div style="margin-top:6px;font-weight:600;">
        ${escapeHtml(item.exp)}
      </div>
      <div style="margin-top:6px;color:#ffb300;font-weight:800;">
        = ${escapeHtml(item.res)}
      </div>
    `;

    historyList.appendChild(div);
  });
  }

  function exportHistoryFile() {
    const content = savedCalculations
      .map((item) => {
        return `${item.date || ""}\n${item.exp}\n${item.res}\n`;
      })
      .join("\n");

    const blob = new Blob(
      [content],
      { type: "text/plain;charset=utf-8" }
    );

    const url = URL.createObjectURL(blob);

    const a = document.createElement("a");

    a.href = url;
    a.download = "historique-construction-master.txt";
    a.click();

    URL.revokeObjectURL(url);
  }

  function escapeHtml(value) {
    return String(value)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;");
  }
const helpModal = document.getElementById("helpModal");
const closeHelp = document.getElementById("closeHelp");

// Sommaire du guide : défile jusqu'à la section
helpModal?.querySelectorAll("[data-goto]").forEach((link) => {
  link.addEventListener("click", () => {
    document
      .getElementById(link.dataset.goto)
      ?.scrollIntoView({ behavior: "smooth", block: "start" });
  });
});
helpModal?.addEventListener("click", (event) => {
  if (event.target === helpModal) helpModal.classList.remove("show");
});

closeHelp?.addEventListener("click", () => {
    helpModal.classList.remove("show");
});

  historyBtn?.addEventListener("click", () => {
    historyPanel?.classList.add("open");
  });

  closeHistory?.addEventListener("click", () => {
    historyPanel?.classList.remove("open");
  });

  clearHistory?.addEventListener("click", () => {
    savedCalculations = [];
    save("cmp_history", savedCalculations);
    renderHistory();
  });

  exportHistory?.addEventListener("click", () => {
    exportHistoryFile();
  });

  aboutBtn?.addEventListener("click", () => {
    aboutModal?.classList.add("show");
  });

  closeAbout?.addEventListener("click", () => {
    aboutModal?.classList.remove("show");
  });

  aboutModal?.addEventListener("click", (event) => {
    if (event.target === aboutModal) {
      aboutModal.classList.remove("show");
    }
  });

const imageModal = document.getElementById("imageModal");
const zoomedImage = document.getElementById("zoomedImage");
const closeImageModal = document.getElementById("closeImageModal");
const zoomIn = document.getElementById("zoomIn");
const zoomOut = document.getElementById("zoomOut");
const zoomReset = document.getElementById("zoomReset");

let imageScale = 1;

function applyImageZoom() {
  if (zoomedImage) {
    zoomedImage.style.transform = `scale(${imageScale})`;
  }
}

document.querySelectorAll(".help-image").forEach((image) => {
  image.addEventListener("click", () => {
    imageScale = 1;
    zoomedImage.src = image.currentSrc || image.src;
    imageModal.classList.add("show");
    applyImageZoom();
  });
});

zoomIn?.addEventListener("click", () => {
  imageScale = Math.min(imageScale + 0.25, 4);
  applyImageZoom();
});

zoomOut?.addEventListener("click", () => {
  imageScale = Math.max(imageScale - 0.25, 1);
  applyImageZoom();
});

zoomReset?.addEventListener("click", () => {
  imageScale = 1;
  applyImageZoom();
});

closeImageModal?.addEventListener("click", () => {
  imageModal?.classList.remove("show");
});
  
  renderHistory();

  updatePrecisionKeys();

  updateDisplay();
  
  
});
