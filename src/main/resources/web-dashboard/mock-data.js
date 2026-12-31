/* All dashboard content is illustrative. Replace this module with API adapters later. */
window.USMP_MOCK = {
  server:{name:"Survival Realm",status:"Online",version:"1.21.x",players:38,maxPlayers:80,uptime:"12d 08h",world:"world",border:4200,borderTarget:6000,chapter:"Overworld",chapterIndex:1},
  goals:[
    {id:"goal-spawn",name:"Build the community hub",category:"Community",description:"Create a welcoming central place for every player.",progress:78,current:390,target:500,status:"active",contributors:24,reward:"Unlocks the next spawn expansion"},
    {id:"goal-farms",name:"Establish food supply",category:"Infrastructure",description:"Build a reliable shared food production network.",progress:100,current:250,target:250,status:"completed",contributors:18,reward:"Overworld milestone"},
    {id:"goal-museum",name:"Fill the first exhibition wing",category:"Collection",description:"Contribute unique items to the community museum.",progress:42,current:21,target:50,status:"active",contributors:12,reward:"Museum wing access"},
    {id:"goal-nether",name:"Prepare the Nether route",category:"Exploration",description:"Gather resources and prepare a safe route to the Nether.",progress:12,current:6,target:50,status:"locked",contributors:0,reward:"Nether chapter prerequisite"}
  ],
  chapters:[
    {id:"overworld",name:"Overworld",subtitle:"A world worth building together",status:"active",progress:68,description:"Establish the foundations of a lasting community.",requirements:["Community hub","Food supply","First museum wing"],tasks:8,done:5},
    {id:"nether",name:"Nether",subtitle:"Beyond the familiar",status:"locked",progress:0,description:"Prepare for dangerous terrain and rare resources.",requirements:["Complete Overworld foundations","Prepare the Nether route"],tasks:7,done:0},
    {id:"end",name:"The End",subtitle:"The final frontier",status:"locked",progress:0,description:"Work together towards the End and the Dragon challenge.",requirements:["Complete Nether progression"],tasks:6,done:0},
    {id:"quality",name:"Quality of Life",subtitle:"Make the world feel like home",status:"upcoming",progress:0,description:"Community improvements and long-term convenience.",requirements:["Complete the core journey"],tasks:5,done:0}
  ],
  players:[
    {name:"Blocksmith",uuid:"a1b2c3d4",role:"Member",joined:"12 days ago",playtime:"46h 22m",contributions:42,achievements:18,status:"Online",lastSeen:"Now"},
    {name:"CaveRunner",uuid:"b2c3d4e5",role:"Member",joined:"3 weeks ago",playtime:"38h 10m",contributions:36,achievements:15,status:"Online",lastSeen:"Now"},
    {name:"MossyOak",uuid:"c3d4e5f6",role:"Builder",joined:"1 month ago",playtime:"82h 05m",contributions:31,achievements:24,status:"Offline",lastSeen:"2 hours ago"},
    {name:"EnderAtlas",uuid:"d4e5f6a7",role:"Member",joined:"5 days ago",playtime:"19h 44m",contributions:28,achievements:9,status:"Online",lastSeen:"Now"},
    {name:"QuartzFox",uuid:"e5f6a7b8",role:"Moderator",joined:"2 months ago",playtime:"114h 02m",contributions:24,achievements:31,status:"Offline",lastSeen:"Yesterday"},
    {name:"FernCraft",uuid:"f6a7b8c9",role:"Member",joined:"9 days ago",playtime:"27h 51m",contributions:19,achievements:12,status:"Offline",lastSeen:"4 hours ago"}
  ],
  events:[
    {name:"Community build night",date:"Today · 20:00",type:"Community",status:"upcoming",description:"Bring your materials and help finish the central plaza."},
    {name:"Ancient city expedition",date:"Tomorrow · 18:30",type:"Exploration",status:"upcoming",description:"A coordinated expedition into the deep dark."},
    {name:"First harvest festival",date:"Dec 27 · 19:00",type:"Community",status:"active",description:"Celebrate the first shared food supply milestone."},
    {name:"Spawn foundations",date:"Dec 22 · 16:00",type:"Milestone",status:"past",description:"The first community build milestone was reached."}
  ],
  museum:[
    {name:"Dragon Egg",category:"Relics",rarity:"Mythic",donor:"Realm Keeper",state:"Registered"},
    {name:"Heart of the Sea",category:"Treasures",rarity:"Rare",donor:"Blocksmith",state:"Donated"},
    {name:"Echo Shard",category:"Relics",rarity:"Uncommon",donor:"CaveRunner",state:"Donated"},
    {name:"Music Disc — Otherside",category:"Records",rarity:"Rare",donor:"MossyOak",state:"Registered"},
    {name:"Sniffer Egg",category:"Natural History",rarity:"Rare",donor:"FernCraft",state:"Missing"},
    {name:"Trident",category:"Artifacts",rarity:"Uncommon",donor:"—",state:"Missing"}
  ],
  history:[
    {date:"Today, 18:42",title:"A new player joined the realm",detail:"EnderAtlas joined the community.",kind:"player"},
    {date:"Today, 16:10",title:"Community goal progress updated",detail:"Build the community hub reached 78%.",kind:"goal"},
    {date:"Yesterday, 21:05",title:"Food supply milestone completed",detail:"The shared food supply goal was completed.",kind:"milestone"},
    {date:"Dec 28, 14:32",title:"Worldborder expanded",detail:"The Overworld border expanded to 4,200 blocks.",kind:"world"},
    {date:"Dec 27, 19:20",title:"Harvest festival started",detail:"The first harvest festival event is now active.",kind:"event"}
  ],
  modules:[
    {name:"Goals & Progression",id:"goals",status:"Enabled",description:"Community goals, chapters and unlock graph."},
    {name:"World Border",id:"world-border",status:"Enabled",description:"Progress-based world border expansion."},
    {name:"Museum",id:"museum",status:"Enabled",description:"Donations, registrations and collection tracking."},
    {name:"Events",id:"events",status:"Enabled",description:"Scheduled and region-bound community events."},
    {name:"Statistics",id:"statistics",status:"Disabled",description:"Lifetime and seasonal player metrics."},
    {name:"Web Dashboard",id:"web-dashboard",status:"Preview",description:"Public and administrative browser interface."}
  ]
};