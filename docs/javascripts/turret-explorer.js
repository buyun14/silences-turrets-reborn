(function () {
  const MAX_CMP = 4;
  const FACTIONS = [
    { key: "all", label: "全部阵营" },
    { key: "driving", label: "驱动 / 机械" },
    { key: "electric", label: "电弧 / 等离子" },
    { key: "acid", label: "酸蚀" },
    { key: "nether", label: "下界 / 灵魂" },
    { key: "support", label: "支援 / 光环" },
  ];
  const SORTS = [
    { key: "default", label: "默认分组" },
    { key: "dps", label: "峰值 DPS ↓" },
    { key: "damage", label: "峰值伤害 ↓" },
    { key: "range", label: "射程 ↓" },
    { key: "hp", label: "生命值 ↓" },
    { key: "armor", label: "护甲 ↓" },
    { key: "cd", label: "冷却时间 ↑" },
  ];

  const selectedIds = [];

  function init() {
    const root = document.getElementById("turret-explorer");
    if (!root || root.dataset.mounted === "1") return;
    root.dataset.mounted = "1";

    const jsonUrl = root.dataset.json || "../data/turrets.json";
    const iconPrefix = root.dataset.iconPrefix || "../assets/icons/turrets/";

    fetch(jsonUrl)
      .then((r) => r.json())
      .then((payload) => mountExplorer(root, payload.turrets || [], iconPrefix))
      .catch(() => {
        root.innerHTML = "";
      });
  }

  function mountExplorer(root, turrets, iconPrefix) {
    const byId = new Map(turrets.map((t) => [t.id, t]));
    const state = { q: "", faction: "all", tier: "all", sort: "default" };

    // Collect the static fallback nodes so we can toggle them cleanly when filtering.
    const staticNodes = [];
    const article = root.closest("article") || root.parentElement;
    if (article) {
      let cur = root.nextElementSibling;
      while (cur) {
        if (cur.tagName === "H2" || cur.classList.contains("turret-grid")) {
          staticNodes.push(cur);
        }
        cur = cur.nextElementSibling;
      }
    }

    // Attach quick-compare toggle badges onto static turret cards.
    staticNodes.forEach((node) => {
      if (!node.classList.contains("turret-grid")) return;
      node.querySelectorAll("a.turret-card").forEach((card) => {
        const href = card.getAttribute("href") || "";
        const tid = href.replace(/\/+$/, "").split("/").pop();
        if (!tid || !byId.has(tid) || card.querySelector(".card-cmp-btn")) return;
        const btn = makeCmpButton(tid);
        card.appendChild(btn);
      });
    });

    root.innerHTML = "";

    const bar = document.createElement("div");
    bar.className = "explorer-bar";

    const search = document.createElement("input");
    search.type = "search";
    search.className = "explorer-search";
    search.placeholder = "搜索炮台名称 / 英文 / ID…";
    search.addEventListener("input", () => {
      state.q = search.value.trim().toLowerCase();
      render();
    });

    const tierSelect = document.createElement("select");
    tierSelect.className = "explorer-select";
    tierSelect.innerHTML = '<option value="all">全部等级</option>' +
      [1, 2, 3, 4, 5].map((n) => `<option value="${n}">Tier ${n}</option>`).join("");
    tierSelect.addEventListener("change", () => {
      state.tier = tierSelect.value;
      render();
    });

    const sortSelect = document.createElement("select");
    sortSelect.className = "explorer-select";
    sortSelect.innerHTML = SORTS.map((s) => `<option value="${s.key}">${s.label}</option>`).join("");
    sortSelect.addEventListener("change", () => {
      state.sort = sortSelect.value;
      render();
    });

    const resetBtn = document.createElement("button");
    resetBtn.type = "button";
    resetBtn.className = "explorer-btn";
    resetBtn.textContent = "重置";
    resetBtn.addEventListener("click", () => {
      state.q = "";
      state.faction = "all";
      state.tier = "all";
      state.sort = "default";
      search.value = "";
      tierSelect.value = "all";
      sortSelect.value = "default";
      render();
    });

    const topRow = document.createElement("div");
    topRow.className = "explorer-row";
    topRow.append(search, tierSelect, sortSelect, resetBtn);

    const chips = document.createElement("div");
    chips.className = "explorer-chips";
    FACTIONS.forEach((f) => {
      const chip = document.createElement("button");
      chip.type = "button";
      chip.className = "explorer-chip" + (f.key === "all" ? " active" : "");
      chip.dataset.faction = f.key;
      chip.textContent = f.label;
      chip.addEventListener("click", () => {
        state.faction = f.key;
        render();
      });
      chips.appendChild(chip);
    });

    const summary = document.createElement("div");
    summary.className = "explorer-summary";

    bar.append(topRow, chips, summary);

    const compareBox = document.createElement("div");
    compareBox.className = "compare-tray";

    const resultsGrid = document.createElement("div");
    resultsGrid.className = "turret-grid explorer-results";

    root.append(bar, compareBox, resultsGrid);

    function makeCmpButton(tid) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "card-cmp-btn";
      btn.dataset.tid = tid;
      btn.title = "加入对比（最多 4 座）";
      btn.addEventListener("click", (e) => {
        e.preventDefault();
        e.stopPropagation();
        toggleCompare(tid);
      });
      syncCmpBtn(btn, tid);
      return btn;
    }

    function syncCmpBtn(btn, tid) {
      const active = selectedIds.includes(tid);
      btn.classList.toggle("active", active);
      btn.textContent = active ? "✓ 已选" : "+ 对比";
    }

    function toggleCompare(tid) {
      const idx = selectedIds.indexOf(tid);
      if (idx >= 0) {
        selectedIds.splice(idx, 1);
      } else {
        if (selectedIds.length >= MAX_CMP) selectedIds.shift();
        selectedIds.push(tid);
      }
      document.querySelectorAll(".card-cmp-btn").forEach((b) => syncCmpBtn(b, b.dataset.tid));
      renderCompare();
    }

    function renderCompare() {
      if (selectedIds.length === 0) {
        compareBox.style.display = "none";
        compareBox.innerHTML = "";
        return;
      }
      compareBox.style.display = "block";
      const items = selectedIds.map((id) => byId.get(id)).filter(Boolean);
      const maxVal = (fn) => Math.max(1, ...items.map(fn));
      const metrics = [
        { label: "峰值 DPS≈", fn: (t) => t.dps_estimate || 0, fmt: (t) => (t.dps_estimate || 0).toFixed(1) },
        { label: "峰值伤害", fn: (t) => Math.max(t.damage, t.damage_max), fmt: (t) => (t.damage_max > t.damage ? `${t.damage}→${t.damage_max}` : `${t.damage}`) },
        { label: "射程 (格)", fn: (t) => t.range, fmt: (t) => `${t.range}` },
        { label: "生命值", fn: (t) => t.hp, fmt: (t) => `${t.hp}` },
        { label: "护甲", fn: (t) => t.armor, fmt: (t) => `${t.armor}` },
        { label: "冷却 (t)", fn: (t) => t.cooldown_ticks, fmt: (t) => `${t.cooldown_ticks}t (${(t.cooldown_ticks / 20).toFixed(2)}s)` },
      ];

      let html = '<div class="compare-head"><b>炮台属性并排对比 (' + items.length + '/' + MAX_CMP + ')</b>' +
        '<button type="button" class="explorer-btn compare-clear">清空对比</button></div>' +
        '<div class="compare-scroll"><table class="compare-table"><thead><tr><th>指标</th>';
      for (const t of items) {
        html += `<th><a href="${t.id}/"><img src="${iconPrefix}${t.id}.png" alt=""><span>${t.name_zh}</span></a>` +
          `<button type="button" class="cmp-rm" data-tid="${t.id}" title="移除">×</button></th>`;
      }
      html += "</tr></thead><tbody>";
      for (const m of metrics) {
        const cap = maxVal(m.fn);
        html += `<tr><td>${m.label}</td>`;
        for (const t of items) {
          const pct = Math.min(100, Math.round((m.fn(t) / cap) * 100));
          html += `<td><div class="compare-val">${m.fmt(t)}</div><div class="compare-bar"><span style="width:${pct}%"></span></div></td>`;
        }
        html += "</tr>";
      }
      html += "</tbody></table></div>";
      compareBox.innerHTML = html;

      compareBox.querySelector(".compare-clear")?.addEventListener("click", () => {
        selectedIds.length = 0;
        document.querySelectorAll(".card-cmp-btn").forEach((b) => syncCmpBtn(b, b.dataset.tid));
        renderCompare();
      });
      compareBox.querySelectorAll(".cmp-rm").forEach((b) => {
        b.addEventListener("click", () => toggleCompare(b.dataset.tid));
      });
    }

    function render() {
      chips.querySelectorAll(".explorer-chip").forEach((c) => {
        c.classList.toggle("active", c.dataset.faction === state.faction);
      });

      const isFiltered = state.q !== "" || state.faction !== "all" || state.tier !== "all" || state.sort !== "default";
      staticNodes.forEach((n) => {
        n.style.display = isFiltered ? "none" : "";
      });
      resultsGrid.style.display = isFiltered ? "grid" : "none";

      if (!isFiltered) {
        summary.textContent = `当前显示全部 ${turrets.length} 座炮台 · 点击卡片右上角「+ 对比」可并排比较 2–4 座炮台`;
        return;
      }

      const list = turrets.filter((t) => {
        if (state.faction !== "all" && t.faction !== state.faction) return false;
        if (state.tier !== "all" && String(t.tier) !== state.tier) return false;
        if (state.q) {
          const hay = `${t.name_zh} ${t.name_en} ${t.id} ${t.faction_zh || ""}`.toLowerCase();
          if (!hay.includes(state.q)) return false;
        }
        return true;
      });

      if (state.sort === "dps") list.sort((a, b) => b.dps_estimate - a.dps_estimate);
      else if (state.sort === "damage") list.sort((a, b) => Math.max(b.damage, b.damage_max) - Math.max(a.damage, a.damage_max));
      else if (state.sort === "range") list.sort((a, b) => b.range - a.range);
      else if (state.sort === "hp") list.sort((a, b) => b.hp - a.hp);
      else if (state.sort === "armor") list.sort((a, b) => b.armor - a.armor);
      else if (state.sort === "cd") list.sort((a, b) => a.cooldown_ticks - b.cooldown_ticks);

      summary.textContent = `匹配 ${list.length} / ${turrets.length} 座炮台`;
      resultsGrid.innerHTML = "";

      if (list.length === 0) {
        resultsGrid.innerHTML = '<p class="explorer-empty">没有符合筛选条件的炮台。</p>';
        return;
      }

      for (const t of list) {
        const card = document.createElement("a");
        card.className = `turret-card faction-${t.faction}`;
        card.href = `${t.id}/`;
        const metricText = t.dps_estimate > 0 ? `DPS ${t.dps_estimate} · ${t.range}m` : `射程 ${t.range}m`;
        card.innerHTML = `<img src="${iconPrefix}${t.id}.png" alt=""><span>${t.name_zh}</span><small>T${t.tier} · ${metricText}</small>`;
        card.appendChild(makeCmpButton(t.id));
        resultsGrid.appendChild(card);
      }
    }

    renderCompare();
    render();
  }

  if (typeof document$ !== "undefined" && document$.subscribe) {
    document$.subscribe(init);
  } else {
    document.addEventListener("DOMContentLoaded", init);
  }
})();
