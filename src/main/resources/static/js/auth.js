(() => {
  const mem = new Map();
  function safeStorage(type) {
    try {
      const s = type === "local" ? window.localStorage : window.sessionStorage;
      const k = "__t__" + Math.random();
      s.setItem(k, "1");
      s.removeItem(k);
      return s;
    } catch {
      return {
        getItem: (k) => mem.get(k) || null,
        setItem: (k, v) => {
          mem.set(k, String(v));
        },
        removeItem: (k) => {
          mem.delete(k);
        },
      };
    }
  }
  const session = safeStorage("session");
  const local = safeStorage("local");
  const AXON_PREFIX = "axon_";
  function clearPrefixed(s) {
    try {
      const len = Number(s?.length || 0);
      for (let i = len - 1; i >= 0; i--) {
        const k = s?.key?.(i);
        if (k?.startsWith(AXON_PREFIX)) s.removeItem(k);
      }
    } catch {}
  }

  async function fetchMe() {
    try {
      const r = await fetch("/auth/me", {
        headers: { Accept: "application/json" },
        credentials: "include",
      });
      if (!r.ok) return { authenticated: false, roles: [], username: null, displayName: null };
      const j = await r.json();
      return {
        authenticated: !!j.authenticated,
        roles: Array.isArray(j.roles) ? j.roles : [],
        username: j.username || null,
        displayName: j.displayName || null,
        email: j.email || null,
        verified: !!j.verified,
        stateOfLicensure: j.stateOfLicensure || null,
        licenseNumber: j.licenseNumber || null,
      };
    } catch {
      return { authenticated: false, roles: [], username: null, displayName: null };
    }
  }

  function hasRole(roles, role) {
    return (
      Array.isArray(roles) && roles.some((r) => String(r).toUpperCase() === role.toUpperCase())
    );
  }

  async function init() {
    const me = await fetchMe();
    const isClinician = hasRole(me.roles, "ROLE_CLINICIAN");
    // Choose storage: clinicians -> session, others -> local
    const store = isClinician ? session : local;
    // If clinician, scrub any persisted local keys with our prefix for safety
    if (isClinician) {
      try {
        const len = Number(local?.length || 0);
        for (let i = len - 1; i >= 0; i--) {
          const k = local?.key?.(i);
          if (k?.startsWith(AXON_PREFIX)) local.removeItem(k);
        }
      } catch {}
    }
    const ctx = { ...me, isClinician, storage: store };
    window.axon = window.axon || {};
    window.axon.ctx = ctx;
    window.axon.get = (key, def) => {
      try {
        const v = ctx.storage.getItem(AXON_PREFIX + key);
        return v == null ? def : v;
      } catch {
        return def;
      }
    };
    window.axon.set = (key, val) => {
      try {
        ctx.storage.setItem(AXON_PREFIX + key, String(val));
      } catch {}
    };
    window.axon.clearAll = () => {
      clearPrefixed(local);
      clearPrefixed(session);
    };
    window.axon.logout = async () => {
      try {
        // Prefer API logout to clear HttpOnly cookies
        const r = await fetch("/auth/logout", { method: "POST", credentials: "include" });
        if (!r.ok) {
          // Fallback to framework logout if configured
          await fetch("/logout", { method: "POST", credentials: "include" });
        }
      } catch {}
      try {
        window.axon.clearAll();
      } catch {}
      try {
        window.location.assign("/");
      } catch {}
    };
    // Remember helper: bind input value to storage
    window.axon.remember = (el, key, { event = "input" } = {}) => {
      try {
        const saved = window.axon.get(key);
        if (saved != null && typeof el.value !== "undefined") el.value = saved;
        el.addEventListener(event, () => window.axon.set(key, el.value));
      } catch {}
    };

    // For non-clinical users, schedule a gentle refresh to avoid re-login between visits
    if (ctx.authenticated && !ctx.isClinician) {
      let backoff = 600000; // 10 min
      async function tick() {
        if (document.hidden) return; // pause in background
        try {
          const r = await fetch("/auth/refresh", { method: "POST", credentials: "include" });
          if (!r.ok) backoff = Math.min(backoff * 2, 3600000);
          else backoff = 600000; // cap at 60m
        } catch {
          backoff = Math.min(backoff * 2, 3600000);
        }
      }
      function schedule() {
        try {
          setTimeout(async () => {
            await tick();
            schedule();
          }, backoff);
        } catch {}
      }
      schedule();
    }
    return ctx;
  }

  window.axon = window.axon || {};
  window.axon.init = init;
  // As an extra guard, scrub any persisted local keys on tab close for clinicians
  try {
    window.addEventListener("beforeunload", () => {
      try {
        if (window.axon?.ctx?.isClinician) clearPrefixed(local);
      } catch {}
    });
  } catch {}
})();
