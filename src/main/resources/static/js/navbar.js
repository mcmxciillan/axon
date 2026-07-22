(() => {
  function el(tag, attrs, children) {
    const e = document.createElement(tag);
    if (attrs)
      Object.entries(attrs).forEach(([k, v]) => {
        if (k === "class") e.className = v;
        else if (k === "html") e.innerHTML = v;
        else e.setAttribute(k, v);
      });
    (children || []).forEach((c) => e.appendChild(c));
    return e;
  }

  async function ensureAuthCtx() {
    try {
      return await (window.axon?.init?.() || Promise.resolve({ authenticated: false, roles: [] }));
    } catch {
      return { authenticated: false, roles: [] };
    }
  }

  function buildNav(ctx) {
    const nav = el("nav", { class: "auth-nav" });
    const links = {
      dashboard: el("a", { href: "/dashboard.html" }, [document.createTextNode("Dashboard")]),
      forum: el("a", { href: "/forum.html" }, [document.createTextNode("Forum")]),
      navigator: el("a", { href: "/navigator.html" }, [document.createTextNode("Navigator")]),
      assistant: el("a", { id: "navAssistant", href: "/clinician-assistant.html" }, [
        document.createTextNode("Assistant"),
      ]),
      account: el("a", { id: "navAccount", href: "/account.html" }, [
        document.createTextNode("Account"),
      ]),
      login: el("a", { id: "navLogin", href: "/login.html" }, [document.createTextNode("Login")]),
      register: el("a", { id: "navRegister", href: "/register.html" }, [
        document.createTextNode("Register"),
      ]),
      logout: el("a", { id: "navLogout", href: "/logout" }, [document.createTextNode("Logout")]),
    };
    // Default visibility
    if (ctx.authenticated) {
      links.login.classList.add("hidden");
      links.register.classList.add("hidden");
    } else {
      links.account.classList.add("hidden");
      links.logout.classList.add("hidden");
      links.assistant.classList.add("hidden");
    }
    const rolesArr = Array.isArray(ctx.roles) ? ctx.roles : [];
    const isClin = rolesArr.some((r) => String(r).includes("CLINICIAN"));
    const isMod = rolesArr.some((r) => String(r).includes("MODERATOR"));
    if (!(isClin || isMod)) links.assistant.classList.add("hidden");

    // Wire logout
    try {
      links.logout.addEventListener("click", (e) => {
        e.preventDefault();
        window.axon?.logout?.();
      });
    } catch {}

    // Order
    [
      links.dashboard,
      links.forum,
      links.navigator,
      links.assistant,
      links.account,
      links.login,
      links.register,
      links.logout,
    ].forEach((a) => nav.appendChild(a));
    return nav;
  }

  async function renderNavbar() {
    const ctx = await ensureAuthCtx();
    let header = document.querySelector("header.app-header");
    if (!header) {
      header = el("header", { class: "app-header" });
      // Insert at top of body
      document.body.insertBefore(header, document.body.firstChild || null);
    }
    // Keep existing page title if present; otherwise, add brand title
    let h1 = header.querySelector("h1");
    if (!h1) {
      h1 = el("h1", {}, [document.createTextNode("Axon")]);
      header.appendChild(h1);
    }
    // Replace any existing nav with our standard one
    const oldNav = header.querySelector("nav.auth-nav");
    if (oldNav) {
      try {
        oldNav.remove();
      } catch {}
    }
    header.appendChild(buildNav(ctx));
  }

  try {
    if (document.readyState === "loading")
      document.addEventListener("DOMContentLoaded", renderNavbar);
    else renderNavbar();
  } catch {
    renderNavbar();
  }
})();
