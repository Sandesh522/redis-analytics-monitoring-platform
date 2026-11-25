"use strict";

const byId = (id) => document.getElementById(id);
const number = new Intl.NumberFormat();
const milliseconds = (ms) =>
  ms.toLocaleString("en-US", { maximumFractionDigits: 2 });
const recent = [];
let reports = [];
let hits = 0;
let total = 0;
let totalMs = 0;
let selected = null;
let canClear = false;

function message(text, error = false) {
  byId("status").textContent = text;
  byId("status").classList.toggle("error", error);
}

async function request(url, method = "GET") {
  const response = await fetch(url, {
    method,
    cache: "no-store",
    signal: AbortSignal.timeout(15000),
  });
  if (!response.ok)
    throw new Error(
      `Request failed (HTTP ${response.status}). Check the app, Redis and database, then try again.`,
    );
  return response.status === 204 ? null : response.json();
}

function setBusy(busy) {
  for (const id of ["report", "run", "workload"])
    byId(id).disabled = busy || !reports.length;
  byId("clear").disabled = busy || !canClear;
}

function table(rows) {
  const element = document.createElement("table");
  if (!rows.length) return document.createTextNode("No matching rows.");
  const columns = Object.keys(rows[0]);
  const header = element.createTHead().insertRow();
  for (const key of columns) {
    const cell = document.createElement("th");
    cell.scope = "col";
    cell.textContent =
      key === "state" ? "State code" : key === "count" ? "Customers" : key;
    header.append(cell);
  }
  const body = element.createTBody();
  for (const row of rows) {
    const cells = body.insertRow();
    for (const key of columns) {
      const value = row[key];
      cells.insertCell().textContent =
        typeof value === "number" ? number.format(value) : value;
    }
  }
  return element;
}

function inspect(sample) {
  selected = sample.index;
  byId("report").value = sample.report;
  byId("sql").textContent = sample.sql;
  byId("result-meta").textContent =
    `#${sample.index} · ${sample.cache} · ${milliseconds(sample.elapsedMs)} ms`;
  byId("result").replaceChildren(table(sample.rows));
  for (const bar of byId("chart").children) {
    bar.setAttribute(
      "aria-pressed",
      String(Number(bar.dataset.index) === selected),
    );
  }
}

function renderTrace() {
  const max = Math.max(
    1,
    Math.ceil(Math.max(...recent.map((sample) => sample.elapsedMs))),
  );
  const axis = [max, max / 2, 0].map((value) => {
    const label = document.createElement("span");
    label.textContent = `${milliseconds(value)} ms`;
    return label;
  });
  byId("axis").replaceChildren(...axis);
  byId("empty").hidden = true;
  byId("chart").replaceChildren(
    ...recent.map((sample) => {
      const button = document.createElement("button");
      button.type = "button";
      button.dataset.index = sample.index;
      button.title = `#${sample.index} · ${sample.label} · ${sample.cache} · ${milliseconds(sample.elapsedMs)} ms`;
      button.setAttribute("aria-label", button.title);
      button.setAttribute("aria-pressed", String(selected === sample.index));
      const bar = document.createElement("i");
      bar.className = sample.cache === "HIT" ? "hit" : "miss";
      bar.style.height = `${(100 * sample.elapsedMs) / max}%`;
      button.append(bar);
      button.addEventListener("click", () => inspect(sample));
      return button;
    }),
  );
}

async function run(id) {
  const sample = await request(`api/reports/${encodeURIComponent(id)}`);
  total++;
  if (sample.cache === "HIT") hits++;
  totalMs += sample.elapsedMs;
  sample.index = total;
  recent.push(sample);
  if (recent.length > 24) recent.shift();
  byId("ratio").textContent = `${Math.round((100 * hits) / total)}%`;
  byId("mix").textContent = `${hits} hits · ${total - hits} misses`;
  byId("latency").textContent = `${milliseconds(totalMs / total)} ms`;
  byId("total").textContent = number.format(total);
  renderTrace();
  inspect(sample);
}

async function withControls(action) {
  setBusy(true);
  try {
    await action();
  } catch (error) {
    message(error.message, true);
  } finally {
    setBusy(false);
  }
}

byId("form").addEventListener("submit", (event) => {
  event.preventDefault();
  withControls(async () => {
    await run(byId("report").value);
    message("Query complete. Select a trace bar to revisit a result.");
  });
});

byId("workload").addEventListener("click", () =>
  withControls(async () => {
    const order = [
      "customer-count",
      "customer-count",
      "top-states",
      "top-states",
      "top-states",
      "state-distribution",
      "state-distribution",
      "customer-count",
      "state-distribution",
      "top-states",
      "customer-count",
      "top-states",
    ];
    for (const [index, id] of order.entries()) {
      message(`Running workload · ${index + 1} of ${order.length}`);
      await run(id);
    }
    message("Workload complete. Select a trace bar to inspect a lookup.");
  }),
);

byId("clear").addEventListener("click", () =>
  withControls(async () => {
    await request("cache/clear", "POST");
    message(
      "Cleared the three report keys. The next lookup for each report will be cold.",
    );
  }),
);

byId("report").addEventListener("change", () => {
  const report = reports.find((item) => item.id === byId("report").value);
  byId("sql").textContent = report.sql;
  byId("result-meta").textContent = "";
  byId("result").textContent = "Run this report to see its rows.";
  selected = null;
  for (const bar of byId("chart").children)
    bar.setAttribute("aria-pressed", "false");
});

withControls(async () => {
  const [catalog, config] = await Promise.all([
    request("api/reports"),
    request("api/settings"),
  ]);
  reports = catalog;
  canClear = config.allowCacheClear;
  if (!canClear)
    byId("clear-info").textContent =
      "Cache clearing is disabled for this instance.";
  byId("report").replaceChildren(
    ...reports.map((report) => new Option(report.label, report.id)),
  );
  byId("sql").textContent = reports[0].sql;
  message("API connected. Ready to run a report.");
});
