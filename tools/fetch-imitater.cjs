const fs=require('fs'),path=require('path');
const tree=JSON.parse(fs.readFileSync('tools/seventh-reference/tree.json','utf8')).tree;
const files=tree.filter(x=>/^(reanim\/Imitater[_.]|images\/(Almanac_Imitater|ImitaterSeed)|particles\/Imitater(Clouds|Puffs))/.test(x.path));
(async()=>{fs.mkdirSync('tools/imitater-reference',{recursive:true});for(const f of files){const response=await fetch('https://raw.githubusercontent.com/FregD156/PvZ_Assets/main/'+f.path);if(!response.ok)throw Error(f.path+': '+response.status);fs.writeFileSync(path.join('tools/imitater-reference',path.basename(f.path)),Buffer.from(await response.arrayBuffer()));}console.log('Imitater native files: '+files.length);})().catch(e=>{console.error(e);process.exitCode=1;});
