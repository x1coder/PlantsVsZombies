const fs=require('fs'),path=require('path');
function files(dir){return fs.readdirSync(dir,{withFileTypes:true}).flatMap(e=>e.isDirectory()?files(path.join(dir,e.name)):[path.join(dir,e.name)]);}
const tree=JSON.parse(fs.readFileSync('tools/seventh-reference/tree.json','utf8')).tree;
(async()=>{
 const dest='tools/size-reference';fs.mkdirSync(dest,{recursive:true});
 const rigs=['CherryBomb','Torchwood','Pumpkin','IceShroom'];
 for(const name of rigs){const response=await fetch('https://raw.githubusercontent.com/FregD156/PvZ_Assets/main/reanim/'+name+'.reanim');if(!response.ok)throw Error(name);fs.writeFileSync(path.join(dest,name+'.reanim'),await response.text());}
 const all=files('tools'),known=new Set(all.filter(p=>p.endsWith('.png')).map(p=>path.basename(p,'.png').toUpperCase())),parts=new Map(tree.filter(e=>e.path.startsWith('reanim/')&&e.path.endsWith('.png')).map(e=>[path.basename(e.path,'.png').toUpperCase(),e.path]));
 const missing=new Set();for(const rig of all.filter(p=>p.endsWith('.reanim'))){for(const match of fs.readFileSync(rig,'utf8').matchAll(/<i>IMAGE_REANIM_([^<]+)<\/i>/g)){const key=match[1].toUpperCase();if(!known.has(key)&&parts.has(key))missing.add(parts.get(key));}}
 const queue=[...missing];let i=0;await Promise.all(Array.from({length:4},async()=>{while(i<queue.length){const p=queue[i++],r=await fetch('https://raw.githubusercontent.com/FregD156/PvZ_Assets/main/'+p);if(!r.ok)throw Error(p);fs.writeFileSync(path.join(dest,path.basename(p)),Buffer.from(await r.arrayBuffer()));}}));console.log('Size reference: '+queue.length+' missing native parts');
})().catch(e=>{console.error(e);process.exitCode=1;});
