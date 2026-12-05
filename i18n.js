
const TRANSLATIONS = {
  en: {
    appTitle: "Digital Ration Appointment",
    tagline: "Book your slot. Skip the queue.",
    login: "Login",
    register: "Register",
    newBeneficiary: "New Beneficiary? Register",
    haveAccount: "Already registered? Login",
    rationCardNo: "Ration Card Number",
    name: "Full Name",
    phone: "Mobile Number (10 digits)",
    password: "Password",
    loginBtn: "Login",
    registerBtn: "Create Account",

    welcome: "Welcome",
    bookAppointment: "Book Appointment",
    rationDetails: "Ration Details",
    myToken: "My Token",
    history: "Transaction History",
    logout: "Logout",
    show: "Show",
    hide: "Hide",
    navHome: "Home",
    navBook: "Book",
    navToken: "Token",
    navHistory: "History",
    registeredOk: "Registered successfully. Please login.",
    comingSoon: "Coming soon"
  }
};

function getLang() {
  return "en";
}

function setLang(lang) {
  try {
    localStorage.setItem("lang", "en");
  } catch (e) {}
  applyLang();
}

function t(key) {
  return TRANSLATIONS.en[key] || key;
}

function applyLang() {
  document.documentElement.lang = "en";

  document.querySelectorAll("[data-i18n]").forEach(el => {
    el.textContent = t(el.dataset.i18n);
  });

  document.querySelectorAll(".lang").forEach(el => {
    el.style.display = "none";
  });
}

// Small popup message
function showToast(text) {
  let el = document.getElementById("toast");

  if (!el) {
    el = document.createElement("div");
    el.id = "toast";
    el.className = "toast";
    document.body.appendChild(el);
  }

  el.textContent = text;
  el.classList.add("show");

  setTimeout(() => el.classList.remove("show"), 2000);
}

// Password show / hide
function togglePw(btn) {
  const input = btn.parentElement.querySelector("input");
  const hidden = input.type === "password";

  input.type = hidden ? "text" : "password";
  btn.textContent = hidden ? t("hide") : t("show");
}

document.addEventListener("DOMContentLoaded", applyLang);
