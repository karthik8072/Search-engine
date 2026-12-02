const pageEl = document.querySelector(".page");
const form = document.getElementById("searchForm");
const input = document.getElementById("searchInput");
const clearBtn = document.getElementById("clearBtn");
const statusEl = document.getElementById("status");
const resultsEl = document.getElementById("results");
const rebuildBtn = document.getElementById("rebuildBtn");

function escapeHtml(value = "") {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function safeUrl(rawUrl = "") {
  try {
    const parsed = new URL(rawUrl, window.location.origin);
    if (parsed.protocol === "http:" || parsed.protocol === "https:") {
      return parsed.href;
    }
  } catch (_) {
    // Fallback below
  }
  return "#";
}

clearBtn.addEventListener("click", () => {
  input.value = "";
  input.focus();
});

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  const q = input.value.trim();
  if (!q) return;

  statusEl.textContent = "Searching...";
  resultsEl.innerHTML = "";
  pageEl.classList.add("has-results");

  try {
    const res = await fetch(`/api/search?q=${encodeURIComponent(q)}&limit=10`);
    if (!res.ok) {
      throw new Error(`HTTP ${res.status}`);
    }

    const data = await res.json();
    const results = Array.isArray(data.results) ? data.results : [];
    const count = data.count ?? results.length;

    statusEl.textContent = `Found ${count} result(s) for "${data.query ?? q}"`;

    if (results.length === 0) {
      resultsEl.innerHTML = `<div class="card"><div class="snippet">No matching indexed pages found.</div></div>`;
      return;
    }

    resultsEl.innerHTML = results
      .map((r) => {
        const href = escapeHtml(safeUrl(r.url));
        const title = escapeHtml(r.title || r.url || "Untitled");
        const host = escapeHtml(r.host || "");
        const score = escapeHtml(r.score ?? "");
        const snippet = escapeHtml(r.snippet || "");

        return `
          <div class="card">
            <a href="${href}" target="_blank" rel="noreferrer">${title}</a>
            <div class="meta">${host} • Score: ${score}</div>
            <div class="snippet">${snippet}</div>
          </div>
        `;
      })
      .join("");
  } catch (err) {
    statusEl.textContent = `Search failed (${err.message}). Check backend server.`;
  }
});

rebuildBtn.addEventListener("click", async () => {
  rebuildBtn.disabled = true;
  statusEl.textContent = "Rebuilding index...";

  try {
    const res = await fetch("/api/index/rebuild", { method: "POST" });
    if (!res.ok) {
      throw new Error(`HTTP ${res.status}`);
    }

    const data = await res.json();
    statusEl.textContent = `Index status: ${data.status ?? "completed"}`;
  } catch (err) {
    statusEl.textContent = `Index rebuild failed (${err.message}).`;
  } finally {
    rebuildBtn.disabled = false;
  }
});