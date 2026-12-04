// The MoneyTrail page. Everything shown here comes from our MCP server, through the app's backend.
// No AI on this page: we call the tool ourselves, like MCP Inspector does.
const $ = (id) => document.getElementById(id);
function el(tag, className, text) {
  const e = document.createElement(tag);
  if (className) e.className = className;
  if (text !== undefined) e.textContent = text;   // text only, never HTML
  return e;
}

async function loadTools() {
  try {
    const tools = await (await fetch("/api/tools")).json();
    $("connection").className = "connection ok";
    $("connection-text").textContent = "MoneyTrail MCP · " + tools.length + " tool" + (tools.length === 1 ? "" : "s");
    const box = $("tools");
    tools.forEach((t) => {
      const card = el("div", "tool");
      card.append(el("div", "tool-name", t.name));
      card.append(el("div", "tool-desc", t.description));
      const required = (t.inputSchema && t.inputSchema.required) || [];
      Object.entries((t.inputSchema && t.inputSchema.properties) || {}).forEach(([name, p]) => {
        const line = el("div", "param");
        line.append(el("b", "", name));
        line.append(document.createTextNode(" : " + p.type + (required.includes(name) ? " (required)" : " (optional)")));
        card.append(line);
      });
      box.append(card);
    });
  } catch (e) {
    $("connection").className = "connection bad";
    $("connection-text").textContent = "MoneyTrail MCP not reachable";
  }
}

async function loadTransactions(accountId) {
  const call = await (await fetch("/api/transactions?accountId=" + encodeURIComponent(accountId))).json();
  $("call").textContent = JSON.stringify({ tool: call.tool, arguments: call.arguments }, null, 2)
    + "\n\n→ " + call.result.split("\n").filter(Boolean).length + " rows in " + call.millis + " ms";
  const body = $("rows");
  body.replaceChildren();
  const lines = call.result.split("\n").filter(Boolean);
  lines.forEach((line) => {
    const [id, date, merchant, category, amount, note] = line.split(" | ");
    const tr = el("tr");
    tr.append(el("td", "", id), el("td", "", date), el("td", "", merchant));
    const cat = el("td"); cat.append(el("span", "cat", category)); tr.append(cat);
    tr.append(el("td", "num", "₹" + Number(amount).toLocaleString("en-IN", { minimumFractionDigits: 2 })));
    tr.append(el("td", "note", note));
    body.append(tr);
  });
  $("rows-count").textContent = lines.length + " newest";
}

document.querySelectorAll("#accounts button").forEach((b) => {
  b.onclick = () => {
    document.querySelectorAll("#accounts button").forEach((x) => x.classList.toggle("active", x === b));
    loadTransactions(b.dataset.account);
  };
});

loadTools();
loadTransactions("ICICI-XX07");
