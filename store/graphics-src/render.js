const {chromium}=require('playwright');const fs=require('fs');const path=require('path');
(async()=>{const [src,dst]=process.argv.slice(2);const b=await chromium.launch();
for(const f of fs.readdirSync(src).filter(f=>f.endsWith('.html'))){
 const fg=f.startsWith('feature');const w=fg?1024:1080,h=fg?500:1920;
 const p=await b.newPage({viewport:{width:w,height:h},deviceScaleFactor:1});
 await p.goto('file://'+path.join(src,f));await p.waitForTimeout(200);
 const out=fg?path.join(dst,'feature_graphic_1024x500.png'):path.join(dst,'screenshots','phone_'+f.replace('screen_','').replace('.html','')+'.png');
 await p.screenshot({path:out});await p.close();console.log(out);}
await b.close();})();
