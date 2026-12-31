(() => {
  "use strict";
  const OWNER = "kehlchen";
  const REPO = "usmp";
  const API = `https://api.github.com/repos/${OWNER}/${REPO}`;
  const $ = (id) => document.getElementById(id);
  const number = (value) => new Intl.NumberFormat().format(value ?? 0);
  const date = (value) => value ? new Intl.DateTimeFormat(undefined,{dateStyle:"medium",timeStyle:"short"}).format(new Date(value)) : "—";
  const relative = (value) => {
    if (!value) return "—";
    const seconds = Math.round((Date.now() - new Date(value).getTime()) / 1000);
    const units = [[31536000,"year"],[2592000,"month"],[604800,"week"],[86400,"day"],[3600,"hour"],[60,"minute"]];
    for (const [size,name] of units) if (seconds >= size) return `${Math.floor(seconds/size)} ${name}${Math.floor(seconds/size)===1?"":"s"} ago`;
    return "just now";
  };
  async function get(path) {
    const response = await fetch(path, {headers:{Accept:"application/vnd.github+json"}});
    if (!response.ok) throw new Error(`GitHub API returned ${response.status} for ${path}`);
    return response.json();
  }
  async function getText(path) {
    const response = await fetch(path);
    if (!response.ok) throw new Error(`GitHub raw content returned ${response.status} for ${path}`);
    return response.text();
  }
  async function getAll(path) {
    const items = [];
    for (let page = 1; ; page += 1) {
      const separator = path.includes("?") ? "&" : "?";
      const batch = await get(`${path}${separator}per_page=100&page=${page}`);
      if (!Array.isArray(batch)) throw new Error(`Expected a paginated array from ${path}`);
      items.push(...batch);
      if (batch.length < 100) return items;
    }
  }
  async function optional(path, fallback) { try { return await get(path); } catch { return fallback; } }
  function text(id, value) { $(id).textContent = value ?? "—"; }
  function link(url, label, meta) {
    const item = document.createElement("div"); item.className = "compact-item";
    const a = document.createElement("a"); a.href = url; a.target = "_blank"; a.rel = "noreferrer"; a.textContent = label;
    const small = document.createElement("div"); small.className = "compact-meta"; small.textContent = meta;
    item.append(a,small); return item;
  }
  function renderCommits(items) {
    const root = $("commits-list"); root.replaceChildren();
    if (!items.length) { root.textContent = "No commits found."; return; }
    for (const item of items) {
      const row = document.createElement("div"); row.className = "activity-item";
      const dot = document.createElement("i"); dot.className = "commit-dot";
      const main = document.createElement("div"); main.className = "activity-main";
      const a = document.createElement("a"); a.href = item.html_url; a.target = "_blank"; a.rel = "noreferrer";
      a.textContent = item.commit.message.split("\n")[0];
      const meta = document.createElement("div"); meta.className = "activity-meta";
      meta.textContent = `${item.commit.author?.name || item.author?.login || "Unknown"} · ${relative(item.commit.author?.date)} · ${item.sha.slice(0,7)}`;
      main.append(a,meta); row.append(dot,main); root.append(row);
    }
  }
  function renderList(id, items, empty) {
    const root = $(id); root.replaceChildren();
    if (!items.length) { const p=document.createElement("div");p.className="compact-meta";p.textContent=empty;root.append(p);return; }
    for (const item of items) root.append(link(item.html_url, `#${item.number} · ${item.title}`, `${item.user?.login || "unknown"} · ${relative(item.updated_at)}`));
  }
  function renderChecklist(markdown) {
    const checked = (markdown.match(/^\s*- \[x\]/gim) || []).length;
    const partial = (markdown.match(/^\s*- \[~\]/gim) || []).length;
    const total = (markdown.match(/^\s*- \[(?: |x|~)\]/gim) || []).length;
    const remaining = Math.max(0,total-checked-partial);
    const percent = total ? Math.round(checked/total*100) : 0;
    text("feature-percent", `${percent}%`); $("feature-bar").style.width = `${percent}%`;
    const root=$("feature-stats");root.replaceChildren();
    [[checked,"Complete"],[partial,"Partial"],[remaining,"Remaining"]].forEach(([value,label])=>{
      const card=document.createElement("div");card.className="feature-stat";
      const strong=document.createElement("strong");strong.textContent=number(value);
      const span=document.createElement("span");span.textContent=label;
      card.append(strong,span);root.append(card);
    });
    text("feature-note",`${number(total)} tracked acceptance criteria · ${number(checked)} verified complete. Partially implemented items are shown separately and do not count toward completion.`);
  }
  function renderRun(run) {
    if (!run) { text("ci-status","No workflow runs found"); text("ci-name","—"); return; }
    const conclusion=run.conclusion || run.status || "unknown";
    text("ci-status", conclusion.replaceAll("_"," ").replace(/^./,c=>c.toUpperCase()));
    text("ci-name",run.name); text("ci-branch",run.head_branch || "—");
    text("ci-time",relative(run.updated_at || run.created_at));
    const duration=run.run_started_at && run.updated_at ? Math.max(0,Math.round((new Date(run.updated_at)-new Date(run.run_started_at))/60000)) : null;
    text("ci-duration",duration===null?"—":`${duration} min`);
    $("ci-link").href=run.html_url;
    $("ci-icon").textContent=run.conclusion==="success"?"✓":run.conclusion==="failure"||run.conclusion==="cancelled"?"!":"◌";
    $("ci-icon").className="ci-icon "+(run.conclusion==="success"?"success":run.conclusion==="failure"?"failure":"");
  }
  async function refresh() {
    $("refresh").disabled=true;
    $("refresh").textContent="…";
    $("error-banner").hidden=true;
    try {
      const repo=await get(API);
      const branch=repo.default_branch || "main";
      text("default-branch",branch);text("branch-name",branch);
      text("language",repo.language || "—");text("license",repo.license?.spdx_id || "Not specified");
      const [commits,prs,issues,branches,contributors,releases,runs,checklist,buildStats]=await Promise.all([
        get(`${API}/commits?sha=${encodeURIComponent(branch)}&per_page=100`),
        getAll(`${API}/pulls?state=open`),
        getAll(`${API}/issues?state=open`),
        getAll(`${API}/branches`),
        getAll(`${API}/contributors`),
        optional(`${API}/releases?per_page=1`,[]),
        optional(`${API}/actions/workflows/ci.yml/runs?per_page=1`,{workflow_runs:[]}),
        getText(`https://raw.githubusercontent.com/${OWNER}/${REPO}/${branch}/docs/FEATURE_CHECKLIST.md`),
        optional("./build-stats.json",{})
      ]);
      text("version",buildStats.version || "Development");
      text("commits",buildStats.commitCount==null?"—":number(buildStats.commitCount));
      text("prs",number(prs.length));
      text("issues",number(issues.filter(issue=>!issue.pull_request).length));
      text("contributors",number(contributors.length));
      text("branch-count",number(branches.length));
      text("release-name",releases[0]?.name || releases[0]?.tag_name || "No release yet");
      renderCommits(commits);
      renderList("prs-list",prs,"No open pull requests.");
      renderList("issues-list",issues.filter(issue=>!issue.pull_request).slice(0,5),"No open issues.");
      renderChecklist(checklist);
      renderRun(runs.workflow_runs?.[0]);
      const stamp=new Date();text("updated-at",`UPDATED ${stamp.toLocaleTimeString([], {hour:"2-digit",minute:"2-digit"})}`);text("footer-time",date(stamp));
    } catch (error) {
      $("error-banner").hidden=false;
      $("error-banner").textContent=`Some repository data could not be loaded: ${error.message}. GitHub's public API may be temporarily rate-limited; try refreshing in a moment.`;
    } finally { $("refresh").disabled=false; $("refresh").textContent="↻"; }
  }
  $("refresh").addEventListener("click",refresh);
  refresh();
  window.setInterval(refresh,15*60*1000);
})();