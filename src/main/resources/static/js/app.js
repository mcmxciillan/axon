(() => {
  const form = document.getElementById("searchForm");
  const clearBtn = document.getElementById("clearBtn");
  const list = document.getElementById("providerList");
  const summary = document.getElementById("summary");
  const totalBadge = document.getElementById("totalBadge");
  const loadingEl = document.getElementById("loading");
  const pagination = document.getElementById("pagination");
  const prevBtn = document.getElementById("prevBtn");
  const nextBtn = document.getElementById("nextBtn");
  const pageInfo = document.getElementById("pageInfo");
  const pageSizeSel = document.getElementById("pageSize");
  const toastContainer = document.getElementById("toastContainer");
  const authStatus = document.getElementById("authStatus");
  const loginLink = document.getElementById("loginLink");
  const logoutLink = document.getElementById("logoutLink");
  const registerLink = document.getElementById("registerLink");
  const myProfileLink = document.getElementById("myProfileLink");
  const casesLink = document.getElementById("casesLink");
  const orgsLink = document.getElementById("orgsLink");
  const myProfileSection = document.getElementById("myProfile");
  const casesSection = document.getElementById("cases");
  const orgsSection = document.getElementById("orgs");
  const createOrgForm = document.getElementById("createOrgForm");
  const newOrgName = document.getElementById("newOrgName");
  const orgList = document.getElementById("orgList");
  const orgDetails = document.getElementById("orgDetails");
  const orgNameText = document.getElementById("orgNameText");
  const orgMembers = document.getElementById("orgMembers");
  const myOrgList = document.getElementById("myOrgList");
  const joinOrgBtn = document.getElementById("joinOrgBtn");
  const acceptInviteBtn = document.getElementById("acceptInviteBtn");
  const orgAdminPanel = document.getElementById("orgAdminPanel");
  const setPolicyForm = document.getElementById("setPolicyForm");
  const orgPolicy = document.getElementById("orgPolicy");
  const inviteForm = document.getElementById("inviteForm");
  const inviteUsername = document.getElementById("inviteUsername");
  const leaveOrgBtn = document.getElementById("leaveOrgBtn");
  const invitesPanel = document.getElementById("invitesPanel");
  const orgInvites = document.getElementById("orgInvites");
  const casePanel = document.getElementById("casePanel");
  const caseIdText = document.getElementById("caseIdText");
  const createCaseForm = document.getElementById("createCaseForm");
  const openCaseForm = document.getElementById("openCaseForm");
  const newCaseTitle = document.getElementById("newCaseTitle");
  const openCaseId = document.getElementById("openCaseId");
  const caseMembers = document.getElementById("caseMembers");
  const caseNotes = document.getElementById("caseNotes");
  const caseAttachments = document.getElementById("caseAttachments");
  const caseTasks = document.getElementById("caseTasks");
  const caseAudit = document.getElementById("caseAudit");
  const auditFilterForm = document.getElementById("auditFilterForm");
  const auditActor = document.getElementById("auditActor");
  const auditAction = document.getElementById("auditAction");
  const auditSince = document.getElementById("auditSince");
  const auditUntil = document.getElementById("auditUntil");
  const auditClearBtn = document.getElementById("auditClearBtn");
  const addMemberForm = document.getElementById("addMemberForm");
  const memberUsername = document.getElementById("memberUsername");
  const memberRole = document.getElementById("memberRole");
  const addNoteForm = document.getElementById("addNoteForm");
  const noteContent = document.getElementById("noteContent");
  const uploadForm = document.getElementById("uploadForm");
  const uploadFile = document.getElementById("uploadFile");
  const addTaskForm = document.getElementById("addTaskForm");
  const taskTitle = document.getElementById("taskTitle");
  const taskAssignee = document.getElementById("taskAssignee");
  const taskDueAt = document.getElementById("taskDueAt");
  const grantConsentBtn = document.getElementById("grantConsentBtn");
  const revokeConsentBtn = document.getElementById("revokeConsentBtn");
  const breakGlassForm = document.getElementById("breakGlassForm");
  const breakGlassReason = document.getElementById("breakGlassReason");
  const recentCasesWrap = document.getElementById("recentCasesWrap");
  const recentCases = document.getElementById("recentCases");
  const copyCaseLinkBtn = document.getElementById("copyCaseLinkBtn");
  const profileForm = document.getElementById("profileForm");
  const loadProfileBtn = document.getElementById("loadProfileBtn");
  const deleteProfileBtn = document.getElementById("deleteProfileBtn");
  const profileNpi = document.getElementById("profileNpi");
  const profileEmail = document.getElementById("profileEmail");
  const profileWebsite = document.getElementById("profileWebsite");
  const profileSpecialties = document.getElementById("profileSpecialties");
  const profileBio = document.getElementById("profileBio");

  const state = { page: 0, size: Number(pageSizeSel?.value || 10), last: true, total: 0 };
  let meUsername = null;

  function showToast(message, type = "error", timeout = 3500) {
    const div = document.createElement("div");
    let cls = "toast";
    if (type === "info") cls += " toast--info";
    else if (type === "warn") cls += " toast--warn";
    div.className = cls;
    div.textContent = message;
    toastContainer.appendChild(div);
    setTimeout(() => {
      div.remove();
    }, timeout);
  }

  function buildQuery(params) {
    const qp = new URLSearchParams();
    for (const [k, v] of Object.entries(params)) {
      if (v && String(v).trim().length) qp.append(k, String(v).trim());
    }
    qp.append("page", state.page);
    qp.append("size", state.size);
    return qp.toString();
  }

  function formatName(p) {
    const fn = p.firstName || "";
    const ln = p.lastName || "";
    return `${fn} ${ln}`.trim();
  }

  function render(data) {
    list.innerHTML = "";
    if (!data || !Array.isArray(data.content) || data.content.length === 0) {
      summary.querySelector("#loading")?.classList.add("hidden");
      totalBadge.classList.add("hidden");
      summary.childNodes[0].textContent = "";
      showToast("No providers found.", "warn");
      pagination.classList.add("hidden");
      return;
    }

    loadingEl.classList.add("hidden");
    totalBadge.classList.remove("hidden");
    totalBadge.textContent = `${data.totalElements} total`;

    data.content.forEach((p) => {
      const li = document.createElement("li");
      li.className = "card";
      const name = formatName(p);
      const city = p.city || "";
      const st = p.state || "";
      const zip = p.zipcode || "";
      const phone = p.phoneNumber || "";
      li.innerHTML = `
        <div class="title">${name || "Unknown"} <span class="meta">(NPI: ${p.npi})</span></div>
        <div class="meta">${p.address || ""}${p.address ? ", " : ""}${city}${city ? ", " : ""}${st} ${zip}</div>
        <div class="meta">${phone}</div>
      `;
      list.appendChild(li);
    });

    state.last = data.last;
    state.total = data.totalElements;
    const pageNum = data.number + 1; // zero-based to human
    pageInfo.textContent = `Page ${pageNum} of ${data.totalPages || 1}`;
    prevBtn.disabled = data.first;
    nextBtn.disabled = data.last;
    pagination.classList.remove("hidden");
  }

  function showSection(id) {
    // simple hash-based toggle
    if (id === "myProfile") {
      myProfileSection.classList.remove("hidden");
      document.getElementById("search").classList.add("hidden");
      document.getElementById("results").classList.add("hidden");
      casesSection.classList.add("hidden");
      orgsSection?.classList.add("hidden");
    } else if (id === "cases") {
      casesSection.classList.remove("hidden");
      myProfileSection.classList.add("hidden");
      document.getElementById("search").classList.add("hidden");
      document.getElementById("results").classList.add("hidden");
      orgsSection?.classList.add("hidden");
    } else if (id === "orgs") {
      orgsSection.classList.remove("hidden");
      myProfileSection.classList.add("hidden");
      casesSection.classList.add("hidden");
      document.getElementById("search").classList.add("hidden");
      document.getElementById("results").classList.add("hidden");
      refreshOrgList();
      refreshMyOrgList();
    } else {
      myProfileSection.classList.add("hidden");
      casesSection.classList.add("hidden");
      orgsSection?.classList.add("hidden");
      document.getElementById("search").classList.remove("hidden");
      document.getElementById("results").classList.remove("hidden");
    }
  }

  async function fetchProfile(npi) {
    const resp = await fetch(`/profiles/${encodeURIComponent(npi)}`);
    if (resp.status === 404) return null;
    if (!resp.ok) throw new Error(`Profile fetch failed: ${resp.status}`);
    return await resp.json();
  }

  function fillProfileForm(p) {
    if (!p) return;
    profileNpi.value = p.npi || "";
    profileEmail.value = p.email || "";
    profileWebsite.value = p.website || "";
    profileSpecialties.value = p.specialties || "";
    profileBio.value = p.bio || "";
  }

  async function search() {
    loadingEl.classList.remove("hidden");
    const formData = new FormData(form);
    const params = Object.fromEntries(formData.entries());

    // client-side validation
    const zip = params.zipcode?.trim();
    const st = params.state?.trim();
    const tx = params.taxonomy?.trim();
    if (zip && !/^\d{5}(-?\d{4})?$/.test(zip)) {
      loadingEl.classList.add("hidden");
      showToast("Enter a valid ZIP code (e.g., 27526 or 27526-3834).");
      return;
    }
    if (st && !/^[A-Za-z]{2}$/.test(st)) {
      loadingEl.classList.add("hidden");
      showToast("Enter a valid 2-letter state abbreviation (e.g., NC).");
      return;
    }
    if (tx && !/^[A-Za-z0-9,\s-]+$/.test(tx)) {
      loadingEl.classList.add("hidden");
      showToast("Enter valid taxonomy codes (comma-separated).");
      return;
    }

    // If NPI is specified, hit the by-id endpoint for exact match
    if (params.npi?.trim().length) {
      const resp = await fetch(`/providers/${encodeURIComponent(params.npi.trim())}`);
      if (resp.ok) {
        const p = await resp.json();
        render({
          content: [p],
          numberOfElements: 1,
          totalElements: 1,
          number: 0,
          totalPages: 1,
          first: true,
          last: true,
        });
      } else if (resp.status === 404) {
        render({
          content: [],
          numberOfElements: 0,
          totalElements: 0,
          number: 0,
          totalPages: 1,
          first: true,
          last: true,
        });
      } else {
        loadingEl.classList.add("hidden");
        showToast(`Error: ${resp.status}`);
      }
      return;
    }

    // Build query for /providers
    const query = buildQuery({
      zipcode: params.zipcode,
      firstName: params.firstName,
      lastName: params.lastName,
      city: params.city,
      state: params.state,
      taxonomy: params.taxonomy,
    });

    try {
      const resp = await fetch(`/providers?${query}`);
      if (!resp.ok) {
        loadingEl.classList.add("hidden");
        list.innerHTML = "";
        pagination.classList.add("hidden");
        showToast(`Error: ${resp.status}`);
        return;
      }
      const data = await resp.json();
      render(data);
    } catch (e) {
      loadingEl.classList.add("hidden");
      console.error("Network error during provider search", e);
      showToast("Network error. Please try again.");
    }
  }

  // Lightweight helpers to keep init simple
  async function applyAuthUi() {
    try {
      const r = await fetch("/auth/me");
      if (!r.ok) return;
      const me = await r.json();
      if (!me.authenticated) return;
      meUsername = me.username || null;
      authStatus.classList.remove("hidden");
      const friendly =
        me.displayName && String(me.displayName).trim().length ? me.displayName : me.username;
      authStatus.textContent = `${friendly} (${(me.roles || []).join(", ")})`;
      loginLink.classList.add("hidden");
      registerLink?.classList.add("hidden");
      logoutLink.classList.remove("hidden");
      if ((me.roles || []).includes("CLINICIAN")) {
        myProfileLink.classList.remove("hidden");
        casesLink.classList.remove("hidden");
        orgsLink.classList.remove("hidden");
      }
    } catch (e) {
      console.debug("Auth check failed or unauthenticated", e);
    }
  }

  function restoreSearchForm() {
    try {
      const saved = JSON.parse(localStorage.getItem("lastSearch") || "{}");
      if (!saved || typeof saved !== "object") return;
      for (const [k, v] of Object.entries(saved)) {
        if (k === "size") continue;
        const el = form?.querySelector(`[name="${k}"]`);
        if (el && typeof v === "string") el.value = v;
      }
      if (saved.size && pageSizeSel) {
        pageSizeSel.value = String(saved.size);
        state.size = Number(saved.size);
      }
    } catch (e) {
      console.debug("restoreSearchForm failed", e);
    }
  }

  async function handleDeepLink() {
    try {
      if (!location.hash.startsWith("#case:")) return;
      const id = location.hash.replace("#case:", "").trim();
      if (!id) return;
      showSection("cases");
      const r = await fetch(`/cases/${encodeURIComponent(id)}`);
      if (r.ok && typeof setCurrentCase === "function") {
        setCurrentCase(id);
      }
    } catch (e) {
      console.debug("Deep link open failed", e);
    }
  }

  form.addEventListener("submit", (e) => {
    e.preventDefault();
    try {
      const fd = new FormData(form);
      const params = Object.fromEntries(fd.entries());
      localStorage.setItem("lastSearch", JSON.stringify({ ...params, size: state.size }));
    } catch (e) {
      console.debug("save last search failed", e);
    }
    state.page = 0;
    search();
  });
  clearBtn.addEventListener("click", () => {
    form.reset();
    state.page = 0;
    search();
  });
  prevBtn.addEventListener("click", () => {
    if (state.page > 0) {
      state.page -= 1;
      search();
    }
  });
  nextBtn.addEventListener("click", () => {
    if (!state.last) {
      state.page += 1;
      search();
    }
  });
  pageSizeSel.addEventListener("change", () => {
    state.size = Number(pageSizeSel.value);
    state.page = 0;
    search();
  });

  // initial load
  (async function init() {
    restoreSearchForm();
    await applyAuthUi();
    search();
    handleDeepLink();
    window.addEventListener("hashchange", handleDeepLink);
  })();

  // my profile navigation
  myProfileLink?.addEventListener("click", (e) => {
    e.preventDefault();
    showSection("myProfile");
  });
  casesLink?.addEventListener("click", (e) => {
    e.preventDefault();
    showSection("cases");
  });
  orgsLink?.addEventListener("click", (e) => {
    e.preventDefault();
    showSection("orgs");
  });

  // --- Orgs UI logic ---
  let currentOrg = null;

  async function refreshOrgList() {
    if (!orgList) return;
    try {
      const r = await fetch("/orgs");
      if (!r.ok) {
        orgList.innerHTML = "";
        return;
      }
      const arr = await r.json();
      orgList.innerHTML = "";
      arr.forEach((o) => {
        const li = document.createElement("li");
        li.className = "card";
        li.textContent = `${o.name}`;
        li.addEventListener("click", () => selectOrg(o));
        orgList.appendChild(li);
      });
    } catch (e) {
      console.debug("list orgs failed", e);
      orgList.innerHTML = "";
    }
  }

  async function refreshMyOrgList() {
    if (!myOrgList) return;
    try {
      const r = await fetch("/orgs/mine");
      if (!r.ok) {
        myOrgList.innerHTML = "";
        return;
      }
      const arr = await r.json();
      myOrgList.innerHTML = "";
      arr.forEach((o) => {
        const li = document.createElement("li");
        li.className = "card";
        li.textContent = `${o.name}`;
        li.addEventListener("click", () => selectOrg(o));
        myOrgList.appendChild(li);
      });
    } catch (e) {
      console.debug("list my orgs failed", e);
      myOrgList.innerHTML = "";
    }
  }

  async function refreshOrgMembers() {
    if (!currentOrg) return;
    try {
      const r = await fetch(`/orgs/${encodeURIComponent(currentOrg.id)}/members`);
      if (!r.ok) {
        orgMembers.innerHTML = "";
        return;
      }
      const arr = await r.json();
      orgMembers.innerHTML = "";
      let isAdmin = false;
      (arr || []).forEach((m) => {
        const li = document.createElement("li");
        const uname = m.id?.username || m.username || "";
        const dname = m.displayName && String(m.displayName).trim().length ? m.displayName : uname;
        li.textContent = `${dname} (${m.role})`;
        orgMembers.appendChild(li);
        if (meUsername && uname === meUsername && m.role === "ADMIN") {
          isAdmin = true;
        }
      });
      orgAdminPanel.classList.toggle("hidden", !isAdmin);
      if (isAdmin) {
        await renderOrgMembersWithActions(arr);
      }
    } catch (e) {
      console.debug("list members failed", e);
      orgMembers.innerHTML = "";
    }
  }

  function selectOrg(o) {
    currentOrg = o;
    if (!o) {
      orgDetails.classList.add("hidden");
      return;
    }
    orgDetails.classList.remove("hidden");
    orgNameText.textContent = `${o.name} (#${o.id})`;
    if (orgPolicy) orgPolicy.value = o.joinPolicy || "OPEN";
    refreshOrgMembers();
    refreshOrgInvites();
  }

  createOrgForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const name = (newOrgName.value || "").trim();
    if (!name) {
      showToast("Enter an organization name");
      return;
    }
    try {
      const r = await fetch("/orgs", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ name }),
      });
      if (r.status === 409) {
        showToast("Name already taken", "warn");
        return;
      }
      if (!r.ok) {
        showToast(`Create failed: ${r.status}`);
        return;
      }
      const o = await r.json();
      showToast("Organization created", "info");
      newOrgName.value = "";
      await refreshOrgList();
      await refreshMyOrgList();
      selectOrg(o);
    } catch (err) {
      console.error("create org failed", err);
      showToast("Network error during create");
    }
  });

  joinOrgBtn?.addEventListener("click", async () => {
    if (!currentOrg) return;
    try {
      const r = await fetch(`/orgs/${encodeURIComponent(currentOrg.id)}/join`, { method: "POST" });
      if (r.status === 403) {
        showToast("Join requires an invite", "warn");
        return;
      }
      if (!r.ok) {
        showToast(`Join failed: ${r.status}`);
        return;
      }
      showToast("Joined organization", "info");
      await refreshOrgMembers();
      await refreshMyOrgList();
    } catch (err) {
      console.error("join failed", err);
      showToast("Network error during join");
    }
  });

  acceptInviteBtn?.addEventListener("click", async () => {
    if (!currentOrg) return;
    try {
      const r = await fetch(`/orgs/${encodeURIComponent(currentOrg.id)}/invites/accept`, {
        method: "POST",
      });
      if (r.status === 403) {
        showToast("No invite found", "warn");
        return;
      }
      if (!r.ok) {
        showToast(`Accept failed: ${r.status}`);
        return;
      }
      showToast("Invite accepted", "info");
      await refreshOrgMembers();
      await refreshMyOrgList();
    } catch (err) {
      console.error("accept invite failed", err);
      showToast("Network error during accept");
    }
  });

  setPolicyForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!currentOrg) return;
    try {
      const r = await fetch(`/orgs/${encodeURIComponent(currentOrg.id)}/policy`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ policy: orgPolicy.value }),
      });
      if (r.status === 403) {
        showToast("Only admins can change policy", "warn");
        return;
      }
      if (!r.ok) {
        showToast(`Update failed: ${r.status}`);
        return;
      }
      const o = await r.json();
      currentOrg = o;
      showToast("Policy updated", "info");
    } catch (err) {
      console.error("policy update failed", err);
      showToast("Network error during update");
    }
  });

  inviteForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!currentOrg) return;
    const username = (inviteUsername.value || "").trim();
    if (!username) {
      showToast("Enter a username to invite");
      return;
    }
    try {
      const r = await fetch(`/orgs/${encodeURIComponent(currentOrg.id)}/invites`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username }),
      });
      if (r.status === 403) {
        showToast("Only admins can invite", "warn");
        return;
      }
      if (!r.ok) {
        showToast(`Invite failed: ${r.status}`);
        return;
      }
      inviteUsername.value = "";
      showToast("Invite sent", "info");
      await refreshOrgInvites();
    } catch (err) {
      console.error("invite failed", err);
      showToast("Network error during invite");
    }
  });

  leaveOrgBtn?.addEventListener("click", async () => {
    if (!currentOrg) return;
    if (!confirm("Leave this organization?")) return;
    try {
      const r = await fetch(`/orgs/${encodeURIComponent(currentOrg.id)}/leave`, { method: "POST" });
      if (r.status === 409) {
        showToast("Cannot leave as the last admin", "warn");
        return;
      }
      if (!r.ok && r.status !== 204) {
        showToast(`Leave failed: ${r.status}`);
        return;
      }
      showToast("Left organization", "info");
      await refreshOrgMembers();
      await refreshMyOrgList();
    } catch (err) {
      console.error("leave failed", err);
      showToast("Network error during leave");
    }
  });

  async function refreshOrgInvites() {
    if (!currentOrg || !invitesPanel) return;
    try {
      const r = await fetch(`/orgs/${encodeURIComponent(currentOrg.id)}/invites`);
      if (r.status === 403) {
        invitesPanel.classList.add("hidden");
        return;
      }
      if (!r.ok) {
        invitesPanel.classList.add("hidden");
        return;
      }
      const arr = await r.json();
      orgInvites.innerHTML = "";
      (arr || []).forEach((inv) => {
        const li = document.createElement("li");
        const u = inv.id?.username || inv.username;
        const uName =
          inv.displayName && String(inv.displayName).trim().length ? inv.displayName : u;
        const byName =
          inv.invitedByDisplayName && String(inv.invitedByDisplayName).trim().length
            ? inv.invitedByDisplayName
            : inv.invitedBy;
        li.textContent = `${uName} invited by ${byName}`;
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = "btn btn--sm";
        btn.textContent = "Revoke";
        btn.style.marginLeft = "8px";
        btn.addEventListener("click", async () => {
          const rr = await fetch(
            `/orgs/${encodeURIComponent(currentOrg.id)}/invites/${encodeURIComponent(u)}`,
            { method: "DELETE" },
          );
          if (rr.ok || rr.status === 204) {
            showToast("Invite revoked", "info");
            refreshOrgInvites();
          } else showToast(`Revoke failed: ${rr.status}`);
        });
        li.appendChild(btn);
        orgInvites.appendChild(li);
      });
      invitesPanel.classList.toggle("hidden", (arr || []).length === 0);
    } catch (e) {
      console.debug("list invites failed", e);
      invitesPanel.classList.add("hidden");
    }
  }

  async function renderOrgMembersWithActions(arr) {
    // decorate members list with admin actions for admins; use provided members array
    if (!currentOrg || !Array.isArray(arr) || arr.length === 0) return;
    try {
      let isAdmin = false;
      (arr || []).forEach((m) => {
        if (
          meUsername &&
          (m.id?.username === meUsername || m.username === meUsername) &&
          m.role === "ADMIN"
        )
          isAdmin = true;
      });
      if (!isAdmin) return; // nothing to do
      orgMembers.querySelectorAll("li").forEach((li, idx) => {
        const m = arr[idx];
        if (!m) return;
        const u = m.id?.username || m.username;
        const actions = document.createElement("span");
        actions.style.marginLeft = "8px";
        // role select
        const sel = document.createElement("select");
        sel.innerHTML = `<option value="ADMIN">ADMIN</option><option value="MEMBER">MEMBER</option>`;
        sel.value = m.role;
        sel.addEventListener("change", async () => {
          const rr = await fetch(
            `/orgs/${encodeURIComponent(currentOrg.id)}/members/${encodeURIComponent(u)}/role`,
            {
              method: "POST",
              headers: { "Content-Type": "application/json" },
              body: JSON.stringify({ role: sel.value }),
            },
          );
          if (rr.status === 409) {
            showToast("Cannot demote last admin", "warn");
            sel.value = m.role;
            return;
          }
          if (!rr.ok) {
            showToast(`Role update failed: ${rr.status}`);
            sel.value = m.role;
            return;
          }
          showToast("Role updated", "info");
          await refreshOrgMembers();
        });
        actions.appendChild(sel);
        // remove button
        if (u !== meUsername) {
          const rm = document.createElement("button");
          rm.type = "button";
          rm.className = "btn btn--sm";
          rm.textContent = "Remove";
          rm.style.marginLeft = "6px";
          rm.addEventListener("click", async () => {
            if (!confirm(`Remove @${u}?`)) return;
            const rr = await fetch(
              `/orgs/${encodeURIComponent(currentOrg.id)}/members/${encodeURIComponent(u)}`,
              { method: "DELETE" },
            );
            if (rr.status === 409) {
              showToast("Cannot remove last admin", "warn");
              return;
            }
            if (!rr.ok && rr.status !== 204) {
              showToast(`Remove failed: ${rr.status}`);
              return;
            }
            await refreshOrgMembers();
          });
          actions.appendChild(rm);
        }
        li.appendChild(actions);
      });
    } catch (e) {
      console.debug("decorate members failed", e);
    }
  }

  // profile actions
  loadProfileBtn?.addEventListener("click", async () => {
    const npi = profileNpi.value.trim();
    if (!/^\d{10}$/.test(npi)) {
      showToast("Enter a valid 10-digit NPI.");
      return;
    }
    try {
      const p = await fetchProfile(npi);
      if (!p) {
        showToast("No existing profile found. You can create one by saving.", "info");
        // keep NPI, clear others
        fillProfileForm({ npi, email: "", website: "", specialties: "", bio: "" });
        return;
      }
      fillProfileForm(p);
      showToast("Profile loaded", "info");
    } catch (err) {
      showToast(err.message || "Failed to load profile");
    }
  });

  profileForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const npi = profileNpi.value.trim();
    if (!/^\d{10}$/.test(npi)) {
      showToast("Enter a valid 10-digit NPI.");
      return;
    }
    const body = {
      npi,
      email: profileEmail.value.trim(),
      website: profileWebsite.value.trim(),
      specialties: profileSpecialties.value.trim(),
      bio: profileBio.value.trim(),
    };
    try {
      const resp = await fetch(`/profiles/${encodeURIComponent(npi)}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
        redirect: "follow",
      });
      const ctype = resp.headers.get("content-type") || "";
      if (resp.ok && ctype.includes("application/json")) {
        showToast("Profile saved", "info");
      } else if (
        resp.status === 401 ||
        resp.status === 403 ||
        (!ctype.includes("application/json") && resp.ok)
      ) {
        showToast("Login as a clinician to save.", "warn");
      } else {
        showToast(`Save failed: ${resp.status}`);
      }
    } catch (err) {
      console.error(err);
      showToast("Network error while saving");
    }
  });

  deleteProfileBtn?.addEventListener("click", async () => {
    const npi = profileNpi.value.trim();
    if (!/^\d{10}$/.test(npi)) {
      showToast("Enter a valid 10-digit NPI.");
      return;
    }
    if (!confirm("Delete your profile? This cannot be undone.")) return;
    try {
      const resp = await fetch(`/profiles/${encodeURIComponent(npi)}`, {
        method: "DELETE",
        redirect: "follow",
      });
      const ctype = resp.headers.get("content-type") || "";
      if (resp.status === 204) {
        showToast("Profile deleted", "info");
        fillProfileForm({ npi: "", email: "", website: "", specialties: "", bio: "" });
      } else if (resp.status === 404) {
        showToast("No profile to delete", "warn");
      } else if (
        resp.status === 401 ||
        resp.status === 403 ||
        (!ctype.includes("application/json") && resp.ok)
      ) {
        showToast("Login as a clinician to delete.", "warn");
      } else {
        showToast(`Delete failed: ${resp.status}`);
      }
    } catch (err) {
      console.error(err);
      showToast("Network error while deleting");
    }
  });

  // --- Cases UI logic ---
  if (!createCaseForm) return;
  let currentCaseId = null;
  const NOTES_PAGE_SIZE = 10;
  let notesPage = 0;
  let notesLast = true;
  let loadMoreNotesBtn = null;
  const loadMoreAuditBtn = document.getElementById("loadMoreAuditBtn");
  let auditPage = 0;
  let auditLast = true;

  function loadRecentCases() {
    if (!recentCases) return;
    recentCases.innerHTML = "";
    try {
      const ids = JSON.parse(localStorage.getItem("recentCases") || "[]");
      ids.slice(0, 8).forEach((id) => {
        const pill = document.createElement("button");
        pill.className = "pill";
        pill.textContent = id;
        pill.addEventListener("click", async () => {
          const r = await fetch(`/cases/${encodeURIComponent(id)}`);
          if (r.ok) {
            setCurrentCase(id);
            showSection("cases");
          } else showToast("Case not accessible");
        });
        recentCases.appendChild(pill);
      });
      if (recentCasesWrap) recentCasesWrap.style.display = ids.length ? "block" : "none";
    } catch (e) {
      console.debug("Failed to load recent cases from localStorage", e);
      if (recentCasesWrap) recentCasesWrap.style.display = "none";
    }
  }

  function rememberCase(id) {
    try {
      const ids = JSON.parse(localStorage.getItem("recentCases") || "[]");
      const next = [id, ...ids.filter((x) => x !== id)].slice(0, 16);
      localStorage.setItem("recentCases", JSON.stringify(next));
      loadRecentCases();
    } catch (e) {
      console.debug("Failed to remember case id in localStorage", e);
    }
  }

  function setCurrentCase(id) {
    currentCaseId = id;
    if (id) {
      casePanel.classList.remove("hidden");
      caseIdText.textContent = `#${id}`;
      location.hash = `case:${id}`;
      rememberCase(id);
      refreshMembers();
      notesPage = 0;
      notesLast = true;
      refreshNotes(true);
      refreshAttachments();
      refreshTasks();
      auditPage = 0;
      auditLast = true;
      refreshAudit(true);
    } else {
      casePanel.classList.add("hidden");
      caseIdText.textContent = "";
      caseMembers.innerHTML = "";
      caseNotes.innerHTML = "";
      caseAttachments.innerHTML = "";
    }
  }

  async function refreshMembers() {
    if (!currentCaseId) return;
    const r = await fetch(`/cases/${encodeURIComponent(currentCaseId)}/members`);
    if (!r.ok) {
      caseMembers.innerHTML = "";
      return;
    }
    const arr = await r.json();
    caseMembers.innerHTML = "";
    arr.forEach((m) => {
      const li = document.createElement("li");
      const name = m.displayName?.trim()?.length ? m.displayName : m.username;
      li.textContent = `${name} (${m.role})`;
      if (meUsername && meUsername !== m.username) {
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = "btn btn--sm";
        btn.textContent = "Remove";
        btn.style.marginLeft = "8px";
        btn.addEventListener("click", async () => {
          if (!confirm(`Remove ${m.username} from this case?`)) return;
          const resp = await fetch(
            `/cases/${encodeURIComponent(currentCaseId)}/members/${encodeURIComponent(m.username)}`,
            { method: "DELETE" },
          );
          if (resp.ok || resp.status === 204) {
            await refreshMembers();
            showToast("Member removed", "info");
          } else if (resp.status === 403) {
            showToast("Only owners can remove members", "warn");
          } else {
            showToast(`Remove failed: ${resp.status}`);
          }
        });
        li.appendChild(btn);
      }
      caseMembers.appendChild(li);
    });
  }

  async function refreshNotes(reset = false) {
    if (!currentCaseId) return;
    // initialize Load More button if needed
    if (!loadMoreNotesBtn) {
      loadMoreNotesBtn = document.createElement("button");
      loadMoreNotesBtn.type = "button";
      loadMoreNotesBtn.className = "btn btn--sm";
      loadMoreNotesBtn.textContent = "Load more…";
      loadMoreNotesBtn.addEventListener("click", async () => {
        if (notesLast) return;
        notesPage += 1;
        await refreshNotes(false);
      });
    }
    if (reset) {
      caseNotes.innerHTML = "";
      notesPage = 0;
    }
    const r = await fetch(
      `/cases/${encodeURIComponent(currentCaseId)}/notes?page=${notesPage}&size=${NOTES_PAGE_SIZE}`,
    );
    if (!r.ok) {
      if (reset) caseNotes.innerHTML = "";
      return;
    }
    const page = await r.json();
    (page.content || []).forEach((n) => {
      const li = document.createElement("li");
      const name = n.authorDisplayName?.trim()?.length ? n.authorDisplayName : n.author;
      li.textContent = `${new Date(n.createdAt).toLocaleString()} – ${name}: ${n.content}`;
      caseNotes.appendChild(li);
    });
    notesLast = !!page.last;
    // Toggle Load More visibility
    if (!notesLast) {
      if (!loadMoreNotesBtn.isConnected) caseNotes.parentElement?.appendChild(loadMoreNotesBtn);
      loadMoreNotesBtn.disabled = false;
    } else if (loadMoreNotesBtn?.isConnected) {
      loadMoreNotesBtn.disabled = true;
      loadMoreNotesBtn.remove();
    }
  }

  async function refreshAttachments() {
    if (!currentCaseId) return;
    const r = await fetch(`/cases/${encodeURIComponent(currentCaseId)}/attachments`);
    if (!r.ok) {
      caseAttachments.innerHTML = "";
      return;
    }
    const list = await r.json();
    caseAttachments.innerHTML = "";
    list.forEach((a) => {
      const li = document.createElement("li");
      const link = document.createElement("a");
      link.href = `/cases/${encodeURIComponent(currentCaseId)}/attachments/${encodeURIComponent(a.id)}`;
      link.textContent = `${a.filename} (${a.contentType}, ${a.size} bytes)`;
      link.addEventListener("click", async (e) => {
        e.preventDefault();
        await downloadAttachmentWithProgress(li, link.href, a.filename || "download");
      });
      li.appendChild(link);
      caseAttachments.appendChild(li);
    });
  }

  async function refreshTasks(page = 0, size = 10) {
    if (!currentCaseId || !caseTasks) return;
    const r = await fetch(
      `/cases/${encodeURIComponent(currentCaseId)}/tasks?page=${page}&size=${size}`,
    );
    if (!r.ok) {
      caseTasks.innerHTML = "";
      return;
    }
    const data = await r.json();
    caseTasks.innerHTML = "";
    (data.content || []).forEach((t) => {
      const li = document.createElement("li");
      li.textContent = `${t.title} — ${t.status}${t.assignee ? " @" + t.assignee : ""}${t.dueAt ? " (due " + new Date(t.dueAt).toLocaleString() + ")" : ""}`;
      // status select
      const sel = document.createElement("select");
      sel.style.marginLeft = "8px";
      sel.innerHTML =
        '<option value="TODO">TODO</option><option value="IN_PROGRESS">IN_PROGRESS</option><option value="DONE">DONE</option>';
      sel.value = t.status || "TODO";
      sel.addEventListener("change", async () => {
        const rr = await fetch(
          `/cases/${encodeURIComponent(currentCaseId)}/tasks/${encodeURIComponent(t.id)}/status`,
          {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ status: sel.value }),
          },
        );
        if (!rr.ok) {
          showToast(`Status update failed: ${rr.status}`);
          sel.value = t.status;
          return;
        }
        showToast("Task updated", "info");
        await refreshTasks();
      });
      li.appendChild(sel);
      // delete button
      const del = document.createElement("button");
      del.type = "button";
      del.className = "btn btn--sm";
      del.textContent = "Delete";
      del.style.marginLeft = "8px";
      del.addEventListener("click", async () => {
        const rr = await fetch(
          `/cases/${encodeURIComponent(currentCaseId)}/tasks/${encodeURIComponent(t.id)}`,
          { method: "DELETE" },
        );
        if (rr.ok || rr.status === 204) {
          showToast("Task deleted", "info");
          refreshTasks();
        } else if (rr.status === 403) {
          showToast("Only owner can delete tasks", "warn");
        } else {
          showToast(`Delete failed: ${rr.status}`);
        }
      });
      li.appendChild(del);
      caseTasks.appendChild(li);
    });
  }

  async function refreshAudit(reset = false) {
    if (!currentCaseId || !caseAudit) return;
    if (reset) {
      caseAudit.innerHTML = "";
      auditPage = 0;
    }
    const qp = new URLSearchParams();
    qp.set("page", String(auditPage));
    qp.set("size", "10");
    const a = auditActor?.value?.trim();
    if (a) qp.set("actor", a);
    {
      const ac = auditAction?.value?.trim() || "";
      if (ac.length) qp.set("action", ac);
    }
    const sVal = auditSince?.value?.trim();
    const uVal = auditUntil?.value?.trim();
    // Convert datetime-local to ISO-8601 if provided
    if (sVal) {
      const iso = new Date(sVal).toISOString();
      qp.set("since", iso);
    }
    if (uVal) {
      const iso = new Date(uVal).toISOString();
      qp.set("until", iso);
    }
    const r = await fetch(`/cases/${encodeURIComponent(currentCaseId)}/audit?${qp.toString()}`);
    if (!r.ok) {
      if (reset) caseAudit.innerHTML = "";
      return;
    }
    const page = await r.json();
    (page.content || []).forEach((ev) => {
      const li = document.createElement("li");
      const when = new Date(ev.at).toLocaleString();
      li.textContent = `${when} — ${ev.actor} ${ev.action} ${ev.objectType} ${ev.objectId}${ev.reason ? " (" + ev.reason + ")" : ""}`;
      caseAudit.appendChild(li);
    });
    auditLast = !!page.last;
    if (loadMoreAuditBtn) {
      loadMoreAuditBtn.disabled = auditLast;
      loadMoreAuditBtn.style.display = auditLast ? "none" : "inline-block";
    }
  }

  // --- download helpers ---
  function ensureProgressUi(container, onCancel) {
    let prog = container.querySelector("progress");
    let progText = container.querySelector(".dl-progress-text");
    let cancelBtn = container.querySelector(".dl-cancel-btn");
    if (!prog) {
      prog = document.createElement("progress");
      prog.max = 100;
      prog.value = 0;
      prog.style.marginLeft = "8px";
      progText = document.createElement("span");
      progText.className = "dl-progress-text";
      progText.style.marginLeft = "6px";
      cancelBtn = document.createElement("button");
      cancelBtn.type = "button";
      cancelBtn.className = "btn btn--sm dl-cancel-btn";
      cancelBtn.style.marginLeft = "8px";
      cancelBtn.textContent = "Cancel";
      if (onCancel) cancelBtn.addEventListener("click", onCancel, { once: true });
      container.appendChild(prog);
      container.appendChild(progText);
      container.appendChild(cancelBtn);
    } else {
      prog.value = 0;
      if (cancelBtn && onCancel) {
        cancelBtn.replaceWith(cancelBtn.cloneNode(true));
        cancelBtn = container.querySelector(".dl-cancel-btn");
        cancelBtn.addEventListener("click", onCancel, { once: true });
      }
    }
    progText.textContent = "Starting…";
    return { prog, progText, cancelBtn };
  }

  function cleanupProgressUi(prog, progText, cancelBtn) {
    try {
      prog?.remove();
    } catch (e) {
      console.debug("progress remove fail", e);
    }
    try {
      progText?.remove();
    } catch (e) {
      console.debug("progress text remove fail", e);
    }
    try {
      cancelBtn?.remove();
    } catch (e) {
      console.debug("cancel remove fail", e);
    }
  }

  function parseFilenameFromContentDisposition(cd, fallback) {
    try {
      const re = /filename\*=UTF-8''([^;]+)|filename="?([^";]+)"?/i;
      const m = re.exec(cd || "");
      if (m) {
        return decodeURIComponent(m[1] || m[2] || fallback);
      }
    } catch (e) {
      console.debug("content-disposition parse failed; using fallback filename", e);
    }
    return fallback;
  }

  function initProgressForLength(prog, progText, contentLength) {
    if (contentLength > 0) {
      prog.max = contentLength;
      prog.value = 0;
    } else {
      prog.removeAttribute("value");
      if (progText) progText.textContent = "Downloading…";
    }
  }

  function formatBytes(n) {
    const units = ["B", "KB", "MB", "GB", "TB"];
    let i = 0;
    let v = n;
    while (v >= 1024 && i < units.length - 1) {
      v /= 1024;
      i++;
    }
    return `${v.toFixed(i === 0 ? 0 : 1)} ${units[i]}`;
  }

  function updateProgressUi(prog, progText, received, contentLength, elapsedMs) {
    if (contentLength > 0) {
      prog.value = received;
      const pct = Math.floor((received / contentLength) * 100);
      let extra = "";
      if (elapsedMs > 0) {
        const speed = received / (elapsedMs / 1000); // bytes/sec
        const remain = Math.max(0, contentLength - received);
        const etaSec = speed > 0 ? Math.ceil(remain / speed) : 0;
        extra = ` — ${formatBytes(speed)}/s, ETA ${etaSec}s`;
      }
      if (progText)
        progText.textContent = `${pct}% (${formatBytes(received)} / ${formatBytes(contentLength)})${extra}`;
    } else if (progText) {
      let extra = "";
      if (elapsedMs > 0) {
        const speed = received / (elapsedMs / 1000);
        extra = ` — ${formatBytes(speed)}/s`;
      }
      progText.textContent = `${formatBytes(received)}…${extra}`;
    }
  }

  async function streamToBlobWithProgress(resp, prog, progText) {
    const contentLength = Number(resp.headers.get("content-length") || 0);
    const reader = resp.body?.getReader();
    if (!reader) {
      return await resp.blob();
    }
    initProgressForLength(prog, progText, contentLength);
    const chunks = [];
    let received = 0;
    const startTs = Date.now();
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      if (!value) continue;
      chunks.push(value);
      received += value.length;
      updateProgressUi(prog, progText, received, contentLength, Date.now() - startTs);
    }
    return new Blob(chunks, {
      type: resp.headers.get("content-type") || "application/octet-stream",
    });
  }

  async function downloadAttachmentWithProgress(container, url, fallbackName) {
    const ac = new AbortController();
    const { prog, progText, cancelBtn } = ensureProgressUi(container, () => ac.abort());
    try {
      const resp = await fetch(url, { signal: ac.signal });
      if (resp.status === 429) {
        const ra = resp.headers.get("Retry-After");
        showToast(`Rate limited. Retry after ${ra || "?"}s`, "warn");
        return;
      }
      if (!resp.ok) {
        showToast(`Download failed: ${resp.status}`);
        return;
      }
      const cd = resp.headers.get("content-disposition") || "";
      const filename = parseFilenameFromContentDisposition(cd, fallbackName);
      const blob = await streamToBlobWithProgress(resp, prog, progText);
      const objectUrl = URL.createObjectURL(blob);
      const aTag = document.createElement("a");
      aTag.href = objectUrl;
      aTag.download = filename;
      document.body.appendChild(aTag);
      aTag.click();
      aTag.remove();
      URL.revokeObjectURL(objectUrl);
    } catch (err) {
      if (err?.name === "AbortError") {
        showToast("Download canceled", "warn");
      } else {
        console.error("Download error", err);
        showToast("Network error during download");
      }
    } finally {
      cleanupProgressUi(prog, progText, cancelBtn);
    }
  }

  createCaseForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const title = (newCaseTitle.value || "").trim();
    if (!title) {
      showToast("Enter a case title");
      return;
    }
    const r = await fetch("/cases", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ title }),
    });
    if (!r.ok) {
      showToast(`Create failed: ${r.status}`);
      return;
    }
    const c = await r.json();
    showToast("Case created", "info");
    setCurrentCase(c.id);
  });

  openCaseForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = (openCaseId.value || "").trim();
    if (!id) {
      showToast("Enter a case id");
      return;
    }
    const r = await fetch(`/cases/${encodeURIComponent(id)}`);
    if (!r.ok) {
      showToast(`Open failed: ${r.status}`);
      return;
    }
    setCurrentCase(id);
  });

  addMemberForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!currentCaseId) return;
    const username = (memberUsername.value || "").trim();
    const role = memberRole.value;
    if (!username) {
      showToast("Enter a username");
      return;
    }
    const r = await fetch(`/cases/${encodeURIComponent(currentCaseId)}/members`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username, role }),
    });
    if (!r.ok) {
      showToast(`Add member failed: ${r.status}`);
      return;
    }
    memberUsername.value = "";
    await refreshMembers();
  });

  addNoteForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!currentCaseId) return;
    const content = (noteContent.value || "").trim();
    if (!content) {
      showToast("Enter a note");
      return;
    }
    const r = await fetch(`/cases/${encodeURIComponent(currentCaseId)}/notes`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ content }),
    });
    if (!r.ok) {
      showToast(`Add note failed: ${r.status}`);
      return;
    }
    noteContent.value = "";
    await refreshNotes(true);
  });

  uploadForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!currentCaseId) return;
    const file = uploadFile.files?.[0];
    if (!file) {
      showToast("Choose a file");
      return;
    }
    const bytes = new Uint8Array(await file.arrayBuffer());
    const body = {
      filename: file.name,
      contentType: file.type || "application/octet-stream",
      bytes: Array.from(bytes),
    };
    try {
      const r = await fetch(`/cases/${encodeURIComponent(currentCaseId)}/attachments`, {
        method: "POST",
        headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify(body),
      });
      if (r.status === 429) {
        const ra = r.headers.get("Retry-After");
        showToast(`Rate limited. Retry after ${ra || "?"}s`, "warn");
        return;
      }
      if (!r.ok) {
        const t = await r.text();
        showToast(`Upload failed: ${t || r.status}`);
        return;
      }
      showToast("Uploaded", "info");
      await refreshAttachments();
    } catch (err) {
      console.error("Upload failed", err);
      showToast("Network error during upload");
    }
  });

  addTaskForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!currentCaseId) return;
    const title = (taskTitle.value || "").trim();
    const assignee = (taskAssignee.value || "").trim();
    const dueVal = (taskDueAt.value || "").trim();
    if (!title) {
      showToast("Enter a task title");
      return;
    }
    let dueAt = null;
    if (dueVal) {
      try {
        dueAt = new Date(dueVal).toISOString();
      } catch {
        /* ignore */
      }
    }
    const body = { title, assignee: assignee || null, dueAt };
    const r = await fetch(`/cases/${encodeURIComponent(currentCaseId)}/tasks`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    });
    if (!r.ok) {
      showToast(`Add task failed: ${r.status}`);
      return;
    }
    taskTitle.value = "";
    taskAssignee.value = "";
    taskDueAt.value = "";
    await refreshTasks();
  });

  loadMoreAuditBtn?.addEventListener("click", async () => {
    if (auditLast) return;
    auditPage += 1;
    await refreshAudit(false);
  });

  auditFilterForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    auditPage = 0;
    auditLast = true;
    await refreshAudit(true);
  });

  auditClearBtn?.addEventListener("click", async () => {
    if (auditActor) auditActor.value = "";
    if (auditAction) auditAction.value = "";
    if (auditSince) auditSince.value = "";
    if (auditUntil) auditUntil.value = "";
    auditPage = 0;
    auditLast = true;
    await refreshAudit(true);
  });

  // quick key: '/' focuses the first input in the search form
  document.addEventListener("keydown", (e) => {
    if (e.key !== "/" || e.defaultPrevented) return;
    const tag = document.activeElement?.tagName?.toLowerCase();
    if (tag === "input" || tag === "textarea") return;
    const target = form?.querySelector("input,select,textarea");
    if (target) {
      e.preventDefault();
      target.focus();
    }
  });

  grantConsentBtn?.addEventListener("click", async () => {
    if (!currentCaseId) return;
    const r = await fetch(`/cases/${encodeURIComponent(currentCaseId)}/consents`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: "{}",
    });
    if (!r.ok) {
      showToast(`Grant failed: ${r.status}`);
      return;
    }
    showToast("Consent granted", "info");
  });
  revokeConsentBtn?.addEventListener("click", async () => {
    if (!currentCaseId) return;
    const r = await fetch(`/cases/${encodeURIComponent(currentCaseId)}/consents/revoke`, {
      method: "POST",
    });
    if (!r.ok) {
      showToast(`Revoke failed: ${r.status}`);
      return;
    }
    showToast("Consent revoked", "info");
  });

  breakGlassForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!currentCaseId) return;
    const reason = (breakGlassReason.value || "").trim();
    if (!reason) {
      showToast("Enter a reason for break-glass");
      return;
    }
    const r = await fetch(`/cases/${encodeURIComponent(currentCaseId)}/break-glass`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ reason }),
    });
    if (!r.ok) {
      showToast(`Break-glass failed: ${r.status}`);
      return;
    }
    breakGlassReason.value = "";
    showToast("Break-glass granted", "info");
  });

  // Copy link to case
  copyCaseLinkBtn?.addEventListener("click", async () => {
    if (!currentCaseId) {
      showToast("No case selected");
      return;
    }
    const url = `${location.origin}${location.pathname}#case:${currentCaseId}`;
    try {
      await navigator.clipboard.writeText(url);
      showToast("Case link copied", "info");
    } catch {
      showToast("Copy failed");
    }
  });

  loadRecentCases();
})();
