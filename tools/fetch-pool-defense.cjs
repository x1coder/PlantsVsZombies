// 开发时下载原素材；运行游戏只读取生成的本地PNG和PCM。
const fs=require('fs'),path=require('path');
const tree=JSON.parse(fs.readFileSync('tools/seventh-reference/tree.json','utf8')).tree;
const dir='tools/pool-defense-reference';
const wanted=tree.filter(x=>/^reanim\/(Tallnut[_.]|Zombie_dolphinrider[_.])/.test(x.path)
  ||x.path==='particles/CatapultExplosion.xml'
  ||/^sounds\/(dolphin_appears|dolphin_before_jumping|bonk)\.ogg$/.test(x.path));
(async()=>{
  fs.mkdirSync(dir,{recursive:true});
  async function get(p){const file=path.join(dir,path.basename(p));if(fs.existsSync(file))return;const r=await fetch('https://raw.githubusercontent.com/FregD156/PvZ_Assets/main/'+p);if(!r.ok)throw Error(p+': '+r.status);fs.writeFileSync(file,Buffer.from(await r.arrayBuffer()));}
  for(const part of wanted)await get(part.path);
  const parts=new Map(tree.filter(x=>x.path.endsWith('.png')).map(x=>[path.basename(x.path,'.png').toUpperCase(),x.path]));
  const known=new Set(['tools/zombie-reference',dir].flatMap(p=>fs.readdirSync(p).map(n=>path.basename(n,'.png').toUpperCase())));
  const extra=new Set();
  for(const name of fs.readdirSync(dir).filter(n=>/\.(reanim|xml)$/.test(n))){
    const data=fs.readFileSync(path.join(dir,name),'utf8');
    for(const m of data.matchAll(/<(?:i|Image)>(?:IMAGE_REANIM_|IMAGE_)?([^<]+)<\/(?:i|Image)>/g)){
      const key=m[1].toUpperCase();if(!known.has(key)&&parts.has(key))extra.add(parts.get(key));
    }
  }
  for(const p of extra)await get(p);
  console.log('Native pool-defense files ready: '+(wanted.length+extra.size));
})().catch(e=>{console.error(e);process.exitCode=1;});
