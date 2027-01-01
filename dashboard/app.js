(() => {
  "use strict";
  const OWNER="kehlchen", REPO="usmp", API=`https://api.github.com/repos/${OWNER}/${REPO}`;
  const $=id=>document.getElementById(id);
  const number=value=>new Intl.NumberFormat().format(value??0);
  const date=value=>value?new Intl.DateTimeFormat(undefined,{dateStyle:"medium",timeStyle:"short"}).format(new Date(value)):"—";
  const relative=value=>{
    if(!value)return "—";
    const seconds=Math.round((Date.now()-new Date(value).getTime())/1000);
    for(const [size,name] of [[31536000,"year"],[2592000,"month"],[604800,"week"],[86400,"day"],[3600,"hour"],[60,"minute"]])
      if(seconds>=size){const count=Math.floor(seconds/size);return `${count} ${name}${count===1?"":"s"} ago`;}
    return "just now";
  };
  async function get(path){const response=await fetch(path,{headers:{Accept:"application/vnd.github+json"}});if(!response.ok)throw new Error(`GitHub API returned ${response.status} for ${path}`);return response.json();}
  async function getText(path){const response=await fetch(path);if(!response.ok)throw new Error(`GitHub raw content returned ${response.status} for ${path}`);return response.text();}
  async function getAll(path){const items=[];for(let page=1;;page++){const batch=await get(`${path}${path.includes("?")?"&":"?"}per_page=100&page=${page}`);if(!Array.isArray(batch))throw new Error(`Expected a paginated array from ${path}`);items.push(...batch);if(batch.length<100)return items;}}
  async function optional(path,fallback){try{return await get(path);}catch{return fallback;}}
  function text(id,value){$(id).textContent=value??"—";}
  function link(url,label,meta){const item=document.createElement("div");item.className="compact-item";const a=document.createElement("a");a.href=url;a.target="_blank";a.rel="noreferrer";a.textContent=label;const small=document.createElement("div");small.className="compact-meta";small.textContent=meta;item.append(a,small);return item;}
  function renderCommits(items){const root=$("commits-list");root.replaceChildren();if(!items.length){root.textContent="No commits found.";return;}for(const item of items){const row=document.createElement("div");row.className="activity-item";const dot=document.createElement("i");dot.className="commit-dot";const main=document.createElement("div");main.className="activity-main";const a=document.createElement("a");a.href=item.html_url;a.target="_blank";a.rel="noreferrer";a.textContent=item.commit.message.split("\n")[0];const meta=document.createElement("div");meta.className="activity-meta";meta.textContent=`${item.commit.author?.name||item.author?.login||"Unknown"} · ${relative(item.commit.author?.date)} · ${item.sha.slice(0,7)}`;main.append(a,meta);row.append(dot,main);root.append(row);}}
  function renderList(id,items,empty){const root=$(id);root.replaceChildren();if(!items.length){const p=document.createElement("div");p.className="compact-meta";p.textContent=empty;root.append(p);return;}for(const item of items)root.append(link(item.html_url,`#${item.number} · ${item.title}`,`${item.user?.login||"unknown"} · ${relative(item.updated_at)}`));}
  function parseChecklist(markdown){
    const tasks=[];let featureId="",featureTitle="",category="";
    for(const line of markdown.split(/\r?\n/)){
      const heading=line.match(/^##\s+([A-Z]+-\d+)\s+[–—-]\s+(.+)$/);
      if(heading){featureId=heading[1];featureTitle=heading[2].trim();category=featureId.split("-")[0];continue;}
      const item=line.match(/^\s*[-*]\s+\[( |x|X|~|N\/A)\]\s+(.+)$/);
      if(item&&featureId){const raw=item[1].toLowerCase();tasks.push({id:`${featureId}-${tasks.filter(task=>task.featureId===featureId).length+1}`,featureId,featureTitle,category,status:raw==="x"?"done":raw==="~"?"partial":raw==="n/a"?"na":"todo",description:item[2].replace(/\*\*/g,"").replace(/`/g,"").trim()});}
    }
    return tasks;
  }
  let allTasks=[],filteredTasks=[],taskPage=0;const PAGE_SIZE=40;
  function renderChecklist(markdown){
    allTasks=parseChecklist(markdown);
    const checked=allTasks.filter(task=>task.status==="done").length,partial=allTasks.filter(task=>task.status==="partial").length,na=allTasks.filter(task=>task.status==="na").length;
    const applicable=allTasks.length-na,remaining=allTasks.length-checked-partial-na,percent=applicable?Math.round(checked/applicable*100):0;
    text("feature-percent",`${percent}%`);$("feature-bar").style.width=`${percent}%`;
    const root=$("feature-stats");root.replaceChildren();
    [[checked,"Complete"],[partial,"Partial"],[remaining,"Remaining"]].forEach(([value,label])=>{const card=document.createElement("div");card.className="feature-stat";const strong=document.createElement("strong");strong.textContent=number(value);const span=document.createElement("span");span.textContent=label;card.append(strong,span);root.append(card);});
    text("feature-note",`${number(allTasks.length)} tracked acceptance criteria · ${number(checked)} verified complete. Partially implemented items are shown separately and do not count toward completion.`);
    const categories=[...new Set(allTasks.map(task=>task.category))].sort();
    const select=$("category-filter");select.replaceChildren(new Option("All categories",""));for(const value of categories)select.add(new Option(value,value));
    text("tracker-total",number(allTasks.length));text("tracker-features",number(new Set(allTasks.map(task=>task.featureId)).size));text("tracker-categories",number(categories.length));text("tracker-percent",`${percent}%`);$("tracker-progress-bar").style.width=`${percent}%`;
    applyTaskFilters();
  }
  function applyTaskFilters(){
    const query=$("task-search").value.trim().toLowerCase(),category=$("category-filter").value,status=$("status-filter").value;
    filteredTasks=allTasks.filter(task=>(!category||task.category===category)&&(!status||task.status===status)&&(!query||[task.id,task.featureId,task.featureTitle,task.description].join(" ").toLowerCase().includes(query)));
    taskPage=0;renderTaskPage();
  }
  function renderTaskPage(){
    const root=$("task-list");root.replaceChildren();const pages=Math.max(1,Math.ceil(filteredTasks.length/PAGE_SIZE));taskPage=Math.min(taskPage,pages-1);
    const visible=filteredTasks.slice(taskPage*PAGE_SIZE,(taskPage+1)*PAGE_SIZE);
    text("task-result-count",`${number(filteredTasks.length)} matching criteria`);
    text("task-page",`Page ${taskPage+1} of ${pages}`);
    $("task-prev").disabled=taskPage===0;$("task-next").disabled=taskPage>=pages-1;
    if(!visible.length){const empty=document.createElement("p");empty.className="empty-state";empty.textContent="No checklist items match these filters.";root.append(empty);return;}
    for(const task of visible){
      const row=document.createElement("article");row.className="task-row";
      const marker=document.createElement("span");marker.className=`task-marker ${task.status}`;marker.textContent=task.status==="done"?"✓":task.status==="partial"?"~":task.status==="na"?"—":"";
      const body=document.createElement("div");body.className="task-body";
      const meta=document.createElement("div");meta.className="task-meta";meta.textContent=`${task.featureId} · ${task.category}`;
      const title=document.createElement("strong");title.className="task-feature";title.textContent=task.featureTitle;
      const description=document.createElement("p");description.textContent=task.description;
      body.append(meta,title,description);
      const badge=document.createElement("span");badge.className=`task-status ${task.status}`;badge.textContent=({done:"Verified",partial:"Partial",todo:"Not verified",na:"N/A"})[task.status];
      row.append(marker,body,badge);root.append(row);
    }
  }
  function renderContributors(items){
    const root=$("contributors-list");root.replaceChildren();const visible=items.filter(person=>
      person.login?.toLowerCase()!=="github-actions[bot]" &&
      person.name?.toLowerCase()!=="github-actions[bot]" &&
      person.email?.toLowerCase()!=="41898282+github-actions[bot]@users.noreply.github.com"
    ).sort((a,b)=>(b.contributions||0)-(a.contributions||0));
    if(!visible.length){root.textContent="No public contributor data is available yet.";return;}
    for(const person of visible){
      const card=document.createElement(person.login?"a":"div");card.className="contributor-card";if(person.login){card.href=person.html_url;card.target="_blank";card.rel="noreferrer";}
      if(person.avatar_url){const avatar=document.createElement("img");avatar.src=person.avatar_url;avatar.alt="";avatar.loading="lazy";avatar.width=44;avatar.height=44;card.append(avatar);}else{const avatar=document.createElement("span");avatar.className="contributor-placeholder";avatar.textContent=(person.name||"A").slice(0,1).toUpperCase();card.append(avatar);}
      const info=document.createElement("span");info.className="contributor-info";const name=document.createElement("strong");name.textContent=person.login||person.name||"Anonymous contributor";const count=document.createElement("small");count.textContent=`${number(person.contributions)} attributed commits`;info.append(name,count);card.append(info);
      if(person.login){const arrow=document.createElement("span");arrow.className="contributor-arrow";arrow.textContent="↗";card.append(arrow);}root.append(card);
    }
    text("contributors",number(visible.length));
  }
  function renderRun(run){if(!run){text("ci-status","No workflow runs found");text("ci-name","—");return;}const conclusion=run.conclusion||run.status||"unknown";text("ci-status",conclusion.replaceAll("_"," ").replace(/^./,c=>c.toUpperCase()));text("ci-name",run.name);text("ci-branch",run.head_branch||"—");text("ci-time",relative(run.updated_at||run.created_at));const duration=run.run_started_at&&run.updated_at?Math.max(0,Math.round((new Date(run.updated_at)-new Date(run.run_started_at))/60000)):null;text("ci-duration",duration===null?"—":`${duration} min`);$("ci-link").href=run.html_url;$("ci-icon").textContent=run.conclusion==="success"?"✓":run.conclusion==="failure"||run.conclusion==="cancelled"?"!":"◌";$("ci-icon").className="ci-icon "+(run.conclusion==="success"?"success":run.conclusion==="failure"?"failure":"");}
  async function refresh(){
    $("refresh").disabled=true;$("refresh").textContent="…";$("error-banner").hidden=true;
    try{
      const repo=await get(API),branch=repo.default_branch||"main";text("default-branch",branch);text("branch-name",branch);text("language",repo.language||"—");text("license",repo.license?.spdx_id||"Not specified");
      const [commits,prs,issues,branches,contributors,releases,runs,checklist,buildStats]=await Promise.all([
        get(`${API}/commits?sha=${encodeURIComponent(branch)}&per_page=5`),getAll(`${API}/pulls?state=open`),getAll(`${API}/issues?state=open`),getAll(`${API}/branches`),getAll(`${API}/contributors?anon=1`),optional(`${API}/releases?per_page=1`,[]),optional(`${API}/actions/workflows/ci.yml/runs?per_page=1`,{workflow_runs:[]}),getText(`https://raw.githubusercontent.com/${OWNER}/${REPO}/${branch}/docs/FEATURE_CHECKLIST.md`),optional("./build-stats.json",{})
      ]);
      text("version",buildStats.version||"Development");text("commits",buildStats.commitCount==null?"—":number(buildStats.commitCount));text("prs",number(prs.length));text("issues",number(issues.filter(issue=>!issue.pull_request).length));text("branch-count",number(branches.length));text("release-name",releases[0]?.name||releases[0]?.tag_name||"No release yet");
      renderCommits(commits.slice(0,5));renderList("prs-list",prs,"No open pull requests.");renderList("issues-list",issues.filter(issue=>!issue.pull_request).slice(0,5),"No open issues.");renderChecklist(checklist);renderContributors(contributors);renderRun(runs.workflow_runs?.[0]);
      const stamp=new Date();text("updated-at",`UPDATED ${stamp.toLocaleTimeString([],{hour:"2-digit",minute:"2-digit"})}`);text("footer-time",date(stamp));
    }catch(error){$("error-banner").hidden=false;$("error-banner").textContent=`Some repository data could not be loaded: ${error.message}. GitHub's public API may be temporarily rate-limited; try refreshing in a moment.`;}
    finally{$("refresh").disabled=false;$("refresh").textContent="↻";}
  }
  $("task-search").addEventListener("input",applyTaskFilters);$("category-filter").addEventListener("change",applyTaskFilters);$("status-filter").addEventListener("change",applyTaskFilters);
  $("task-prev").addEventListener("click",()=>{taskPage=Math.max(0,taskPage-1);renderTaskPage();});
  $("task-next").addEventListener("click",()=>{taskPage+=1;renderTaskPage();});
  $("refresh").addEventListener("click",refresh);refresh();window.setInterval(refresh,15*60*1000);
})();