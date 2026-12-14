/* =====================================================================
 * character.js — 鲸屋角色「分块构建」模块 v3
 * ---------------------------------------------------------------------
 * 设计原则：角色不是一堆几何的堆叠，而是 9 个语义独立、可单独校核的块。
 *   legs / skirt / apron / torso / arms / head / hair / headdress / tail
 * 每块：独立函数 build(g, K)，独立 THREE.Group，可 isolate / rebuild /
 *   单独 setVisible，后续可用 .glb 直接替换某一块而不动其余场景。
 * 图形（脸/刺绣/藤纹/褶皱）一律 Canvas 生成贴图，中文一律不进模型。
 * 不依赖网络、不依赖外部模型文件；由 index.html 传入 THREE 与基础 helper。
 * ===================================================================== */
(function(){
'use strict';

var WC = window.WhaleCharacter = {
  version: '3.0-blockwise',
  root: null, ctx: null, registry: {}, order: [],
  build: build, isolate: isolate, showAll: showAll, setVisible: setVisible,
  rebuild: rebuild, stats: stats, setQuality: setQuality
};

/* ---------- 块定义顺序：由内到外、由下到上，避免互相依赖 ---------- */
var DEFS = [
  ['legs',      B_legs,      '腿 / 白过膝袜 / 深蓝玛丽珍鞋'],
  ['skirt',     B_skirt,     '三层裙：蓝竖褶内裙 + 金藤纹开襟外裙 + 白衬裙'],
  ['apron',     B_apron,     '白围裙（小蓝鲸刺绣）+ 腰后大蝴蝶结'],
  ['tail',      B_tail,      '深蓝双叶鲸尾'],
  ['torso',     B_torso,     '束腰双排金扣 / 白竖褶胸衣 / 高领黑蝴蝶结'],
  ['arms',      B_arms,      '泡泡袖 / 长袖 / 抬手挥手与提裙摆'],
  ['head',      B_head,      '3D 椭球头 + 微弧曲面动漫脸'],
  ['hair',      B_hair,      '发帽 / 分缝额发 / 多股大波浪发片 / 呆毛'],
  ['headdress',  B_headdress, '白色荷叶头饰 / 蓝蝴蝶结 / 鲸鳍耳饰']
];

var K = null;   // 构建上下文：THREE、helper、材质、贴图、几何生成器

/* =====================================================================
 * 一、Canvas 贴图（角色专用，全部随模块走，主文件不再持有）
 * ===================================================================== */
function tex(w,h,fn){ return K.ctx.canvasTex(w,h,fn); }

function makeFaceTex(){
  return tex(512,512,function(c,w,h){
    c.clearRect(0,0,w,h);
    // 肤色底：径向渐隐融入 3D 头部
    var sg=c.createRadialGradient(256,246,100,256,246,252);
    sg.addColorStop(0,'#FDE6DA');sg.addColorStop(.68,'#FBE3D6');
    sg.addColorStop(.90,'rgba(251,227,214,.92)');sg.addColorStop(1,'rgba(251,227,214,0)');
    c.fillStyle=sg;c.fillRect(0,0,w,h);
    function eye(cx,cy,s,mirror){
      c.save();c.translate(cx,cy);c.scale(mirror*s,s);
      // 眼白（杏形，眼角略上挑）
      c.fillStyle='#FFFDFB';c.beginPath();
      c.moveTo(-62,2);c.quadraticCurveTo(-44,-46,-2,-46);
      c.quadraticCurveTo(42,-44,60,-10);c.quadraticCurveTo(50,30,6,32);
      c.quadraticCurveTo(-36,30,-62,2);c.fill();
      // 虹膜：上深下浅的蓝渐变 + 瞳孔 + 内圈亮环
      var g=c.createLinearGradient(0,-38,0,30);
      g.addColorStop(0,'#122C63');g.addColorStop(.40,'#2A63C8');g.addColorStop(.80,'#4FA7E6');
      g.addColorStop(1,'#8ADCF6');
      c.fillStyle=g;c.beginPath();c.ellipse(-2,-4,28,33,0,0,7);c.fill();
      c.fillStyle='#0E2A58';c.beginPath();c.ellipse(-2,-6,13,19,0,0,7);c.fill();
      c.strokeStyle='rgba(150,220,250,.65)';c.lineWidth=3;
      c.beginPath();c.ellipse(-2,12,20,10,0,0,Math.PI);c.stroke();
      // 高光：主点 + 小点
      c.fillStyle='#FFFFFF';c.beginPath();c.ellipse(-14,-18,10,12,-.28,0,7);c.fill();
      c.globalAlpha=.85;c.beginPath();c.arc(14,14,5,0,7);c.fill();c.globalAlpha=1;
      // 粗上睫毛 + 外眼角上挑
      c.strokeStyle='#182A52';c.lineWidth=12;c.lineCap='round';
      c.beginPath();c.moveTo(-64,0);c.quadraticCurveTo(-40,-50,2,-48);
      c.quadraticCurveTo(44,-46,62,-12);c.stroke();
      c.lineWidth=8;c.beginPath();c.moveTo(58,-14);c.lineTo(74,-28);c.stroke();
      c.lineWidth=5;c.beginPath();c.moveTo(-56,4);c.lineTo(-68,-6);c.stroke();
      // 下眼睑淡线
      c.strokeStyle='rgba(70,100,165,.55)';c.lineWidth=3;
      c.beginPath();c.moveTo(-44,20);c.quadraticCurveTo(2,40,48,14);c.stroke();
      // 眉
      c.strokeStyle='#25477C';c.lineWidth=8;c.lineCap='round';
      c.beginPath();c.moveTo(-48,-70);c.quadraticCurveTo(-4,-86,44,-66);c.stroke();
      c.restore();
    }
    eye(172,238,1.10,1);eye(340,238,1.10,-1);
    // 腮红（斜向椭圆 + 三道淡线）
    ['#F09A9A','#F09A9A'].forEach(function(){});
    c.fillStyle='rgba(244,146,150,.24)';
    c.beginPath();c.ellipse(126,306,38,18,-.10,0,7);c.fill();
    c.beginPath();c.ellipse(386,306,38,18,.10,0,7);c.fill();
    c.strokeStyle='rgba(226,120,130,.22)';c.lineWidth=2;
    for(var q=0;q<3;q++){
      c.beginPath();c.moveTo(106+q*14,300);c.lineTo(102+q*14,314);c.stroke();
      c.beginPath();c.moveTo(374+q*14,300);c.lineTo(378+q*14,314);c.stroke();
    }
    // 鼻
    c.strokeStyle='rgba(186,124,118,.60)';c.lineWidth=3;
    c.beginPath();c.moveTo(256,292);c.lineTo(249,301);c.quadraticCurveTo(256,305,262,300);c.stroke();
    // 开朗的张口笑（立绘表情，非抿嘴）
    c.fillStyle='#9E4653';c.beginPath();
    c.moveTo(222,330);c.quadraticCurveTo(256,372,290,330);
    c.quadraticCurveTo(258,346,222,330);c.fill();
    c.fillStyle='#FFFFFF';c.beginPath();
    c.moveTo(226,331);c.quadraticCurveTo(256,341,286,331);
    c.quadraticCurveTo(262,337,226,331);c.fill();
    c.fillStyle='rgba(230,120,135,.65)';c.beginPath();
    c.ellipse(256,357,14,6,0,0,7);c.fill();
  });
}
function makeApronTex(){
  return tex(512,512,function(c,w,h){
    c.fillStyle='#FCFAF8';c.fillRect(0,0,w,h);
    for(var i=0;i<w;i+=16){
      c.strokeStyle='rgba(176,172,180,.26)';c.lineWidth=2;
      c.beginPath();c.moveTo(i,0);c.lineTo(i,h);c.stroke();
      c.strokeStyle='rgba(255,255,255,.95)';c.lineWidth=1;
      c.beginPath();c.moveTo(i+5,0);c.lineTo(i+5,h);c.stroke();
    }
    var g=c.createLinearGradient(0,0,w,0);
    g.addColorStop(0,'rgba(116,114,138,.17)');g.addColorStop(.5,'rgba(255,255,255,0)');
    g.addColorStop(1,'rgba(116,114,138,.17)');c.fillStyle=g;c.fillRect(0,0,w,h);
    var vg=c.createLinearGradient(0,250,0,h);
    vg.addColorStop(0,'rgba(0,0,0,0)');vg.addColorStop(1,'rgba(108,106,128,.16)');
    c.fillStyle=vg;c.fillRect(0,250,w,h-250);
    // 小蓝鲸刺绣（第二眼符号）
    c.save();c.translate(256,308);c.scale(2.05,2.05);
    c.fillStyle='#2E6FD8';c.beginPath();
    c.moveTo(-46,0);c.quadraticCurveTo(-40,-30,0,-28);c.quadraticCurveTo(38,-26,45,2);
    c.quadraticCurveTo(22,20,-30,16);c.quadraticCurveTo(-44,12,-46,0);c.fill();
    c.beginPath();c.moveTo(-44,0);c.lineTo(-68,-18);c.lineTo(-63,6);c.fill();
    c.fillStyle='#FCFAF8';c.beginPath();c.arc(-16,-6,3.6,0,7);c.fill();
    c.strokeStyle='#FCFAF8';c.lineWidth=2;
    c.beginPath();c.moveTo(-8,14);c.quadraticCurveTo(18,20,38,10);c.stroke();
    c.fillStyle='#57C8F0';
    for(var k=0;k<3;k++){c.beginPath();c.arc(-14+k*10,-38-k*5,3+k,0,7);c.fill();}
    c.restore();
  });
}
function makeBodiceTex(){
  return tex(256,256,function(c,w,h){
    c.fillStyle='#FAF8F6';c.fillRect(0,0,w,h);
    for(var i=0;i<w;i+=11){
      c.strokeStyle='rgba(186,182,188,.42)';c.lineWidth=2;
      c.beginPath();c.moveTo(i,0);c.lineTo(i,h);c.stroke();
      c.strokeStyle='rgba(255,255,255,.85)';c.lineWidth=1;
      c.beginPath();c.moveTo(i+4,0);c.lineTo(i+4,h);c.stroke();
    }
    var g=c.createLinearGradient(0,0,w,0);
    g.addColorStop(0,'rgba(120,120,142,.18)');g.addColorStop(.5,'rgba(255,255,255,0)');
    g.addColorStop(1,'rgba(120,120,142,.18)');c.fillStyle=g;c.fillRect(0,0,w,h);
  });
}
function makeInnerTex(){
  return tex(256,256,function(c,w,h){
    c.fillStyle='#3A6FB0';c.fillRect(0,0,w,h);
    for(var i=0;i<w;i+=10){
      c.strokeStyle='rgba(18,48,100,.32)';c.lineWidth=2;
      c.beginPath();c.moveTo(i,0);c.lineTo(i,h);c.stroke();
      c.strokeStyle='rgba(158,206,242,.24)';c.lineWidth=1;
      c.beginPath();c.moveTo(i+3,0);c.lineTo(i+3,h);c.stroke();
    }
  });
}
function makeSkirtTex(){
  return tex(512,512,function(c,w,h){
    c.fillStyle='#1C2340';c.fillRect(0,0,w,h);
    var g=c.createLinearGradient(0,0,0,h);
    g.addColorStop(0,'rgba(255,255,255,0)');g.addColorStop(1,'rgba(8,12,32,.58)');
    c.fillStyle=g;c.fillRect(0,0,w,h);
    c.strokeStyle='#C8A45C';c.lineWidth=2.6;
    c.beginPath();c.moveTo(0,466);c.lineTo(w,466);c.stroke();
    c.globalAlpha=.65;c.lineWidth=1.2;
    c.beginPath();c.moveTo(0,477);c.lineTo(w,477);c.stroke();c.globalAlpha=1;
    c.strokeStyle='#C8A45C';c.lineWidth=2.8;
    c.beginPath();
    for(var x=0;x<=w;x+=4){var y=418+Math.sin(x*.055)*14;x?c.lineTo(x,y):c.moveTo(x,y);}
    c.stroke();
    for(var k=0;k<26;k++){
      var px=k*20+8,py=418+Math.sin(px*.055)*14;
      c.fillStyle='#C8A45C';
      c.beginPath();c.ellipse(px+5,py-10,7,3.2,-.6,0,7);c.fill();
      c.beginPath();c.ellipse(px-6,py+8,6,3,.6,0,7);c.fill();
      if(k%4===0){
        c.beginPath();
        for(var p=0;p<5;p++){var a=p*Math.PI*2/5-Math.PI/2;
          var xx=px+Math.cos(a)*5,yy=py-21+Math.sin(a)*5;
          p?c.lineTo(xx,yy):c.moveTo(xx,yy);}
        c.closePath();c.fill();
      }
    }
  });
}

/* =====================================================================
 * 二、专用几何生成器（精致度的关键：不再用管/球阵列糊细节）
 * ===================================================================== */

/* ribbon：沿 CatmullRom 曲线生成带宽变化的双面带状曲面。
   宽度方向取切线在 XY 平面的法向 → 带面正对镜头，像插画发束而非塑料圆管。
   顶点色做深蓝→浅蓝渐变，末端 taper 收尖。 */
function ribbon(p,pts,width,mat,opt){
  opt=opt||{};var T=K.T,V=T.Vector3,seg=opt.seg||44;
  var cv=new T.CatmullRomCurve3(pts.map(function(a){return new V(a[0],a[1],a[2]);}));
  var pos=[],col=[],uv=[],idx=[];
  var cA=new T.Color(opt.c0||'#204A9C'),cB=new T.Color(opt.c1||'#6FD3F2');
  var cMix=new T.Color();
  for(var i=0;i<=seg;i++){
    var t=i/seg,pt=cv.getPoint(t),tan=cv.getTangent(t).normalize();
    var wx=-tan.y,wy=tan.x;var wl=Math.hypot(wx,wy);
    if(wl<1e-5){wx=1;wy=0;wl=1;}
    wx/=wl;wy/=wl;
    var wf=typeof width==='function'?width(t):(Array.isArray(width)?
      width[0]+(width[1]-width[0])*t:width);
    var taper=opt.taper===false?1:
      (1-Math.pow(t,opt.taperPow||2.6)*(opt.tip===undefined?.88:opt.tip));
    var half=wf*taper*.5;
    var roll=opt.roll?Math.sin(t*Math.PI*2*opt.roll)*opt.rollAmp||0:0;
    var dz=opt.depth?opt.depth(t):0;
    pos.push(pt.x+wx*half,pt.y+wy*half,pt.z+roll+dz);
    pos.push(pt.x-wx*half,pt.y-wy*half,pt.z-roll+dz);
    cMix.copy(cA).lerp(cB,Math.pow(t,opt.gradPow||1.25));
    col.push(cMix.r,cMix.g,cMix.b,cMix.r,cMix.g,cMix.b);
    uv.push(0,t,1,t);
    if(i<seg){var a=i*2;idx.push(a,a+1,a+2,a+1,a+3,a+2);}
  }
  var geo=new T.BufferGeometry();
  geo.setAttribute('position',new T.Float32BufferAttribute(pos,3));
  geo.setAttribute('color',new T.Float32BufferAttribute(col,3));
  geo.setAttribute('uv',new T.Float32BufferAttribute(uv,2));
  geo.setIndex(idx);geo.computeVertexNormals();
  var m=mat.clone();m.side=T.DoubleSide;m.vertexColors=true;
  var o=K.mesh(geo,m,p);o.castShadow=opt.shadow!==false;o.receiveShadow=false;
  return o;
}

/* frill：波浪形荷叶边环带（三环曲面，径向褶皱 + 外缘下垂），1 drawcall。
   替代旧版「一圈小球阵列」，真正有布料褶皱的轮廓。 */
function frill(p,o){
  var T=K.T,seg=o.seg||90,a0=o.a0||0,a1=o.a1===undefined?Math.PI*2:o.a1;
  var pos=[],uv=[],idx=[],rings=3;
  for(var i=0;i<=seg;i++){
    var t=i/seg,a=a0+(a1-a0)*t;
    var s=Math.sin(a*(o.folds||18)),s2=Math.sin(a*(o.folds||18)*2+.6);
    for(var r=0;r<rings;r++){
      var q=r/(rings-1);
      var rad=(o.ri||.30)+((o.ro||.46)-(o.ri||.30))*q+(o.amp||.035)*s*q*q;
      var y=(o.y||0)-(o.droop||.06)*q+(o.ampY||.022)*s*q;
      var z=(o.z||0);
      pos.push(Math.cos(a)*rad, y, Math.sin(a)*rad+z);
      uv.push(t,q);
    }
  }
  for(var i2=0;i2<seg;i2++)for(var r2=0;r2<rings-1;r2++){
    var a=i2*rings+r2,b=a+rings;
    idx.push(a,b,a+1,b,b+1,a+1);
  }
  var geo=new T.BufferGeometry();
  geo.setAttribute('position',new T.Float32BufferAttribute(pos,3));
  geo.setAttribute('uv',new T.Float32BufferAttribute(uv,2));
  geo.setIndex(idx);geo.computeVertexNormals();
  var m=(o.mat||K.mat.cream).clone();m.side=T.DoubleSide;
  var ob=K.mesh(geo,m,p);ob.castShadow=true;ob.receiveShadow=true;
  return ob;
}

/* panel：开口锥裙片，底缘做波浪起伏与轻微外扩（裙摆飘动感） */
function panel(p,rt,rb,h,mat,x,y,z,o){
  o=o||{};var T=K.T;
  var g=new T.CylinderGeometry(rt,rb,h,o.seg||56,o.hseg||8,true,o.t0||0,o.tl||Math.PI*2);
  var a=g.attributes.position;
  for(var i=0;i<a.count;i++){
    var px=a.getX(i),py=a.getY(i),pz=a.getZ(i);
    var ang=Math.atan2(pz,px),t=Math.pow((h/2-py)/h,2);
    if(o.wave)py+=Math.sin(ang*(o.folds||9))*o.wave*t;
    if(o.flare){var f=1+o.flare*t*Math.sin(ang*(o.folds||9)+.8);px*=f;pz*=f;}
    a.setXYZ(i,px,py,pz);
  }
  g.computeVertexNormals();
  var ob=K.mesh(g,mat,p,x,y,z);return ob;
}

/* leaf：不居中的挤出片（蝴蝶结叶片、鲸尾叶片、鲸鳍耳饰） */
function leaf(p,draw,mat,depth,o){
  o=o||{};var T=K.T,s=new T.Shape();draw(s);
  var g=new T.ExtrudeGeometry(s,{depth:depth||.05,bevelEnabled:true,
    bevelSize:o.bevel||.012,bevelThickness:o.bevel||.012,bevelSegments:2,curveSegments:14});
  var ob=K.mesh(g,mat,p);
  if(o.x!==undefined)ob.position.set(o.x,o.y||0,o.z||0);
  if(o.ry)ob.rotation.y=o.ry;
  if(o.rz)ob.rotation.z=o.rz;
  return ob;
}
/* bowK：四片蝴蝶结 + 中心结，可指定色/尺寸/朝向 */
function bowK(p,x,y,z,scale,mat){
  var T=K.T,g=new T.Group();p.add(g);g.position.set(x,y,z);g.scale.setScalar(scale);
  leaf(g,function(s){s.moveTo(0,0);s.quadraticCurveTo(-.30,-.22,-.36,.02);
    s.quadraticCurveTo(-.24,.16,0,0);},mat,.055);
  leaf(g,function(s){s.moveTo(0,0);s.quadraticCurveTo(.30,-.22,.36,.02);
    s.quadraticCurveTo(.24,.16,0,0);},mat,.055);
  leaf(g,function(s){s.moveTo(-.02,-.01);s.lineTo(-.16,-.46);
    s.lineTo(.01,-.38);s.lineTo(.05,-.01);},mat,.045);
  leaf(g,function(s){s.moveTo(.02,-.01);s.lineTo(.17,-.48);
    s.lineTo(.00,-.38);s.lineTo(-.05,-.01);},mat,.045);
  K.sph(g,.066,mat,0,0,.055,1,1,.75,12);
  return g;
}

/* =====================================================================
 * 三、九个块（每块只依赖 K，不读写其它块的变量）
 * ===================================================================== */

/* ① 腿 / 白过膝袜 / 深蓝玛丽珍鞋 */
function B_legs(g){
  [-1,1].forEach(function(s){
    K.cyl(g,.088,.076,1.00,K.mat.cream,s*.135,.68,0,14);
    // 袜口罗纹
    K.tor(g,.086,.014,K.mat.white,s*.135,1.16,0,Math.PI/2);
    // 鞋：鞋身 + 白袜露出的鞋头 + 粗跟 + 金环踝带
    K.sph(g,.125,K.mat.navy,s*.135,.110,.070,1,.62,1.48,16);
    K.sph(g,.078,K.mat.cream,s*.135,.098,.165,1,.52,.70,12);
    K.box(g,.145,.17,.10,K.mat.navy,s*.135,.09,-.12);
    K.tor(g,.092,.016,K.mat.gold,s*.135,.215,.01,Math.PI/2);
    K.sph(g,.026,K.mat.gold,s*.135,.228,.10);
  });
}

/* ② 三层裙 */
function B_skirt(g){
  var T=K.T;
  // 蓝色竖褶内裙（完整锥面）
  panel(g,.29,.60,.94,K.mat.inner,0,1.63,0,{seg:56,folds:9,wave:.012,flare:.02});
  // 白色衬裙 + 波浪荷叶边
  panel(g,.60,.66,.10,K.mat.cream,0,1.19,0,{seg:56,folds:12,wave:.018});
  frill(g,{ri:.60,ro:.72,y:1.16,droop:.075,amp:.030,ampY:.024,folds:22,mat:K.mat.cream});
  // 深藏青开襟外裙两片（金藤纹贴图），露蓝色内裙
  [[.30*Math.PI,.70*Math.PI],[1.30*Math.PI,.70*Math.PI]].forEach(function(t){
    panel(g,.30,.71,.96,K.mat.skirt,0,1.63,0,{seg:28,hseg:8,t0:t[0],tl:t[1],
      folds:9,wave:.028,flare:.035});
    frill(g,{ri:.68,ro:.75,y:1.18,droop:.055,amp:.024,ampY:.018,folds:18,
      a0:t[0],a1:t[0]+t[1],mat:K.mat.cream});
    K.tor(g,.70,.012,K.mat.goldLine,0,1.22,0,Math.PI/2);
  });
  // 裙摆两处金蝴蝶结（立绘识别点）
  bowK(g,-.50,1.52,.55,.62,K.mat.gold);
  bowK(g, .54,1.49,.50,.62,K.mat.gold);
}

/* ③ 白围裙 + 腰后大白蝴蝶结 */
function B_apron(g){
  panel(g,.32,.55,.90,K.mat.apron,0,1.76,.035,
    {seg:36,hseg:8,t0:-Math.PI*.44,tl:Math.PI*.88,folds:8,wave:.010});
  frill(g,{ri:.52,ro:.63,y:1.32,droop:.085,amp:.030,ampY:.026,folds:20,
    a0:-Math.PI*.44,a1:Math.PI*.88,z:.035,mat:K.mat.cream});
  frill(g,{ri:.38,ro:.46,y:2.19,droop:.055,amp:.020,ampY:.014,folds:16,
    a0:-Math.PI*.42,a1:Math.PI*.84,z:.035,mat:K.mat.cream});
  var bb=bowK(g,0,2.10,-.34,1.34,K.mat.cream);bb.rotation.y=Math.PI;
}

/* ④ 深蓝双叶鲸尾（竖立尾鳍，从腰后右侧伸出） */
function B_tail(g){
  var T=K.T,t=new T.Group();g.add(t);t.position.set(.52,1.82,-.44);t.rotation.y=.16;
  // 尾柄：从腰后斜伸到分叉点 (.15,.05)
  ribbon(t,[[0,-.34,.0],[.05,-.18,-.01],[.11,-.04,-.01],[.15,.05,0]],.155,
    K.mat.hairRibbon,{c0:'#1B2550',c1:'#2B3A78',seg:20,taper:false,shadow:false});
  var o={x:.15,y:.05,z:0};
  // 上叶（大，朝右上弯月形）
  leaf(t,function(s){s.moveTo(0,0);s.quadraticCurveTo(.18,.38,.60,.74);
    s.quadraticCurveTo(.82,.90,.96,.80);s.quadraticCurveTo(.66,.52,.30,.22);
    s.quadraticCurveTo(.12,.10,0,0);},K.mat.navy2,.085,o);
  // 下叶（略小，朝右下）
  leaf(t,function(s){s.moveTo(0,0);s.quadraticCurveTo(.20,-.22,.56,-.46);
    s.quadraticCurveTo(.76,-.62,.90,-.54);s.quadraticCurveTo(.60,-.26,.28,-.10);
    s.quadraticCurveTo(.12,-.02,0,0);},K.mat.navy2,.085,o);
  // 叶尖浅蓝（贴在主叶轮廓内，前移一薄层避免 z-fighting）
  leaf(t,function(s){s.moveTo(.60,.70);s.quadraticCurveTo(.82,.90,.96,.80);
    s.lineTo(.80,.68);s.quadraticCurveTo(.70,.56,.54,.48);},K.mat.hairLightFlat,.02,
    {x:.15,y:.05,z:.10});
  leaf(t,function(s){s.moveTo(.56,-.44);s.quadraticCurveTo(.76,-.62,.90,-.54);
    s.lineTo(.74,-.44);s.quadraticCurveTo(.62,-.34,.48,-.26);},K.mat.hairLightFlat,.02,
    {x:.15,y:.05,z:.10});
}

/* ⑤ 束腰 / 胸衣 / 高领黑蝴蝶结 */
function B_torso(g){
  var T=K.T;
  K.cyl(g,.29,.30,.32,K.mat.navy,0,2.24,0,28);
  [-1,1].forEach(function(s){for(var k=0;k<3;k++)
    K.sph(g,.032,K.mat.gold,s*.098,2.36-k*.108,.292,1,1,.62,10);});
  K.tor(g,.30,.016,K.mat.goldLine,0,2.09,0,Math.PI/2);
  K.tor(g,.30,.016,K.mat.goldLine,0,2.39,0,Math.PI/2);
  K.cyl(g,.235,.278,.44,K.mat.bodice,0,2.59,0,32);
  // 前襟黑扣
  for(var fb=0;fb<3;fb++)K.sph(g,.026,K.mat.navy,0,2.74-fb*.105,.262,1,1,.6,10);
  // 高领 + 黑蝴蝶结 + 蓝宝石
  K.cyl(g,.118,.128,.12,K.mat.navy,0,2.84,0,18);
  var tie=new T.Group();g.add(tie);tie.position.set(0,2.80,.15);
  leaf(tie,function(s){s.moveTo(0,0);s.quadraticCurveTo(-.13,-.09,-.15,.01);
    s.quadraticCurveTo(-.10,.09,0,0);},K.mat.navy,.05);
  leaf(tie,function(s){s.moveTo(0,0);s.quadraticCurveTo(.13,-.09,.15,.01);
    s.quadraticCurveTo(.10,.09,0,0);},K.mat.navy,.05);
  K.sph(tie,.038,K.mat.blueGem,0,0,.055,1,1,.7,12);
}

/* ⑥ 手臂：右上举挥手 / 左提裙摆，袖口白褶边，简化五指 */
function B_arms(g){
  var T=K.T;
  [-1,1].forEach(function(s){
    // 肩部白色荷叶边（露肩设计）
    frill(g,{ri:.10,ro:.20,y:2.74,droop:.045,amp:.018,ampY:.012,folds:10,
      a0:s>0?0:Math.PI,a1:(s>0?0:Math.PI)+Math.PI,mat:K.mat.cream});
    K.sph(g,.150,K.mat.navy,s*.30,2.66,0,1,1.06,1,16);   // 泡泡袖
    var arm;
    if(s===1){ // 画面右：抬臂挥手
      arm=K.cyl(g,.095,.076,.56,K.mat.navy,.44,2.62,.04,14);arm.rotation.z=-.85;
      K.tor(g,.082,.028,K.mat.cream,.66,2.84,.05,Math.PI/2);
      K.sph(g,.075,K.mat.skin,.70,2.90,.06,1,1.05,.85,14);
      // 张开的手指（4 根细管）
      for(var f=0;f<4;f++){
        var a=K.cyl(g,.014,.010,.13,K.mat.skin,.66+f*.032,3.02+f*.018,.06+f*.012,7);
        a.rotation.z=-.30+f*.22;
      }
    }else{     // 画面左：手轻提裙摆
      arm=K.cyl(g,.095,.076,.58,K.mat.navy,-.40,2.36,.05,14);arm.rotation.z=.28;
      K.tor(g,.082,.028,K.mat.cream,-.48,2.11,.07,Math.PI/2);
      K.sph(g,.076,K.mat.skin,-.50,2.04,.10,1,1,.82,14);
      for(var f2=0;f2<3;f2++){
        var a2=K.cyl(g,.013,.009,.10,K.mat.skin,-.53+f2*.025,1.97,.12,7);
        a2.rotation.z=.18;
      }
    }
  });
}

/* ⑦ 头：3D 椭球 + 微弧曲面动漫脸片 */
function B_head(g){
  var T=K.T;
  K.sph(g,.224,K.mat.skin,0,3.00,.01,1,1.15,.94,28);
  // 下巴略收：小椭球补下巴轮廓
  K.sph(g,.140,K.mat.skin,0,2.885,.055,1,.72,.90,16);
  var fg=new T.PlaneGeometry(.44,.40,12,10),fp=fg.attributes.position;
  for(var i=0;i<fp.count;i++){
    var fx=fp.getX(i),fy=fp.getY(i);
    fp.setZ(i,.032*(1-(fx/.22)*(fx/.22))*(1-(fy/.20)*(fy/.20)));
  }
  fg.computeVertexNormals();
  var face=K.mesh(fg,K.mat.face,g,0,2.985,.216);
  face.castShadow=false;face.receiveShadow=false;face.renderOrder=3;
  // 耳朵
  [-1,1].forEach(function(s){
    K.sph(g,.052,K.mat.skin,s*.222,2.99,-.005,1,1.35,.65,12);
  });
}

/* ⑧ 头发：发帽 + 分缝额发 + 多股大波浪带状发片 + 呆毛 + 后编发 */
function B_hair(g){
  var T=K.T;
  // 后脑发体（椭球）
  K.sph(g,.230,K.mat.hair,0,2.98,-.075,1,1.10,.90,22);
  // 发帽：只覆盖额头以上，不包住脸
  K.mesh(new T.SphereGeometry(.240,36,22,0,Math.PI*2,0,Math.PI*.40),
    K.mat.hair,g,0,3.005,-.012);
  // 分缝额发（带尖角的整片）
  leaf(g,function(s){s.moveTo(-.225,.095);s.quadraticCurveTo(-.145,.215,0,.165);
    s.quadraticCurveTo(.135,.225,.225,.085);s.lineTo(.205,.005);
    s.quadraticCurveTo(.100,.115,.020,.030);
    s.quadraticCurveTo(-.070,.120,-.205,.005);s.closePath();},
    K.mat.hair,.035,{x:0,y:3.095,z:.205});
  // 两侧细鬓发
  ribbon(g,[[-.225,3.15,.08],[-.255,3.07,.15],[-.235,2.96,.18]],.060,
    K.mat.hairRibbon,{c0:'#234FA8',c1:'#3E82D8',seg:14,taper:false});
  ribbon(g,[[.225,3.15,.08],[.255,3.07,.15],[.235,2.96,.18]],.060,
    K.mat.hairRibbon,{c0:'#234FA8',c1:'#3E82D8',seg:14,taper:false});
  // 多股大波浪长发：带宽渐变 + 深蓝→浅蓝顶点色 + 末端收尖内卷
  [-1,1].forEach(function(s){
    var specs=[
      {ox:.20,zz:-.09,w:.155,sw:1.00,ex:.34,ey:1.22},
      {ox:.25,zz:-.14,w:.135,sw:1.18,ex:.40,ey:1.12},
      {ox:.30,zz:-.19,w:.115,sw:1.34,ex:.46,ey:1.30}
    ];
    specs.forEach(function(q,j){
      var zz=q.zz, k=s*q.sw;
      ribbon(g,[
        [s*q.ox,3.10,zz],
        [s*(.29+j*.045),2.76,zz-.045],
        [s*(.26+j*.055),2.40,zz-.085],
        [s*(.37+j*.060),2.02,zz-.10],
        [s*(.31+j*.050),1.68,zz-.07],
        [s*(q.ex+.06),q.ey+.20,zz+.01],
        [s*(q.ex-.02),q.ey,zz+.07]
      ],q.w,K.mat.hairRibbon,{c0:'#1D3F8F',c1:j===2?'#7CD9F4':'#58BEEC',
        seg:52,taperPow:3.2,tip:.90,roll:1,rollAmp:.012,
        depth:function(t){return k*.012*Math.sin(t*Math.PI);}});
      // 发丝高光细带
      ribbon(g,[
        [s*(q.ox+.01),3.09,zz+.045],[s*(.30+j*.05),2.76,zz+.01],
        [s*(.29+j*.05),2.36,zz-.02],[s*(.35+j*.05),2.00,zz-.03]
      ],.020,K.mat.hairRibbon,{c0:'#4E9BE0',c1:'#8ADCF6',seg:26,
        taperPow:2.0,tip:.95,shadow:false});
    });
    // 左侧大飘发（立绘的动势线）
    if(s===-1){
      ribbon(g,[[-.24,2.62,-.12],[-.52,2.48,-.14],[-.74,2.22,-.12],
        [-.62,1.98,-.08],[-.80,1.78,-.04]],.20,K.mat.hairRibbon,
        {c0:'#204A9C',c1:'#6FD3F2',seg:36,taperPow:2.4,tip:.88,
         roll:1,rollAmp:.02});
      ribbon(g,[[-.30,2.20,-.16],[-.60,2.00,-.16],[-.84,1.66,-.10],
        [-.70,1.42,-.04]],.145,K.mat.hairRibbon,
        {c0:'#2454A8',c1:'#7CD9F4',seg:32,taperPow:2.6,tip:.92});
    }
  });
  // 呆毛：立绘里不对称的 C 形大弧（不做闭合圆环，避免像光环）
  ribbon(g,[[.01,3.21,-.02],[-.15,3.34,-.03],[-.21,3.50,-.05],
    [-.08,3.59,-.06],[.09,3.54,-.07],[.17,3.42,-.07]],.030,K.mat.hairRibbon,
    {c0:'#2E6FD8',c1:'#7CD9F4',seg:30,taperPow:3.0,tip:.94});
  // 后脑编发与蓝蝴蝶结（三视图背面特征）
  ribbon(g,[[-.21,3.08,-.20],[-.09,2.99,-.245],[.09,3.02,-.245]],.065,
    K.mat.hairRibbon,{c0:'#204A9C',c1:'#3E82D8',seg:16,taper:false});
  ribbon(g,[[.21,3.08,-.20],[.09,2.99,-.245],[-.09,3.02,-.245]],.065,
    K.mat.hairRibbon,{c0:'#204A9C',c1:'#3E82D8',seg:16,taper:false});
  var hb=bowK(g,0,3.00,-.248,.64,K.mat.blueBow);hb.rotation.y=Math.PI;
}

/* ⑨ 白色荷叶头饰 / 蓝蝴蝶结 / 鲸鳍耳饰 */
function B_headdress(g){
  var T=K.T;
  var crown=K.mesh(new T.SphereGeometry(.247,32,18,0,Math.PI*2,0,Math.PI*.30),
    K.mat.cream,g,0,3.16,-.015);crown.scale.set(1,.56,1);
  frill(g,{ri:.238,ro:.335,y:3.155,droop:.052,amp:.026,ampY:.020,
    folds:20,mat:K.mat.cream});
  bowK(g,.235,3.15,.075,.46,K.mat.blueBow);
  [-1,1].forEach(function(s){
    leaf(g,function(sh){sh.moveTo(0,0);sh.quadraticCurveTo(s*.12,.085,s*.235,.025);
      sh.quadraticCurveTo(s*.13,-.075,0,0);},K.mat.navySoft,.045,
      {x:s*.222,y:3.035,z:-.015,ry:s*.32});
  });
}

/* =====================================================================
 * 四、装配 / 块级接口
 * ===================================================================== */
function build(ctx){
  WC.ctx=ctx;
  var T=ctx.THREE;
  K={
    T:T, ctx:ctx,
    mesh:ctx.mesh, box:ctx.box, cyl:ctx.cyl, sph:ctx.sph, tor:ctx.tor,
    mat:{}
  };
  var m=K.mat;
  m.cream      = ctx.M('#F5EFE2',.94);
  m.white      = ctx.M('#FFFFFF',.90);
  // 金色带微弱自发光：屋内背光处也不发暗发棕
  m.gold       = ctx.M('#E6C274',.28,.72,{emissive:new T.Color('#3A2A0C'),emissiveIntensity:.38});
  m.goldLine   = ctx.M('#D8B264',.35,.70,{emissive:new T.Color('#2A1D06'),emissiveIntensity:.30});
  m.navy       = ctx.M('#1C2340',.76);
  m.navy2      = ctx.M('#2A3560',.72);
  m.navySoft   = ctx.M('#232B4C',.80);
  m.hair       = ctx.M('#2E6FD8',.62);
  m.hairRibbon = ctx.M('#FFFFFF',.60,0,{side:T.DoubleSide,vertexColors:true});
  m.hairLightFlat = ctx.M('#69C6F0',.55);
  m.skin       = ctx.M('#FBE3D6',.90);
  m.blueGem    = ctx.M('#2E6FD8',.35,.25);
  m.blueBow    = ctx.M('#2E6FD8',.58);
  m.inner      = ctx.M('#FFFFFF',.90);m.inner.map=makeInnerTex();
  m.skirt      = ctx.M('#FFFFFF',.82);m.skirt.map=makeSkirtTex();m.skirt.side=T.DoubleSide;
  m.apron      = ctx.M('#FFFFFF',.92);m.apron.map=makeApronTex();m.apron.side=T.DoubleSide;
  m.bodice     = ctx.M('#FFFFFF',.86);m.bodice.map=makeBodiceTex();
  m.face       = new T.MeshBasicMaterial({map:makeFaceTex(),transparent:true,
    depthWrite:false,side:T.DoubleSide,polygonOffset:true,polygonOffsetFactor:-2});

  var root=new T.Group();root.name='WhaleGirl';
  root.position.set(-.42,0,1.22);root.rotation.y=.16;
  ctx.hut.add(root);WC.root=root;
  WC.registry={};WC.order=[];
  DEFS.forEach(function(d){
    var bg=new T.Group();bg.name='block:'+d[0];root.add(bg);
    d[1](bg);                      // 逐块独立构建
    WC.registry[d[0]]={group:bg,build:d[1],label:d[2]};
    WC.order.push(d[0]);
  });
  // 角色专用柔和补光（夜景也立得住）
  var gl=new T.PointLight(0xFFF0DC,.85,4.6,2);
  gl.position.set(-.42,2.75,2.15);ctx.scene.add(gl);
  WC.light=gl;
  return root;
}
function isolate(name){
  var r=WC.registry;
  if(name&&!r[name])return false;
  Object.keys(r).forEach(function(k){r[k].group.visible=!name||k===name;});
  // 现成 GLB 模型启用时，逐块校核自动让位，避免两套角色叠加
  if(WC.external)WC.external.visible=false;
  return true;
}
function showAll(){isolate(null);}
function setVisible(name,v){if(WC.registry[name])WC.registry[name].group.visible=!!v;}
function rebuild(name){
  var r=WC.registry[name];if(!r)return false;
  var g=r.group;while(g.children.length)g.remove(g.children[0]);
  r.build(g);return true;
}
function setQuality(q){
  // 低档：隐藏高光发丝带与部分荷叶边（低端机降级用）
  var low=q==='low';
  Object.keys(WC.registry).forEach(function(k){
    var g=WC.registry[k].group;
    g.children.forEach(function(o){
      if(low&&o.material&&o.material.vertexColors&&o.geometry.attributes.position.count<60)
        o.visible=false;
      else o.visible=true;
    });
  });
}
function stats(){
  var out={version:WC.version,blocks:[]};
  WC.order.forEach(function(k){
    var g=WC.registry[k].group,dc=0,tri=0;
    g.traverse(function(o){
      if(!o.isMesh)return;dc++;
      var idx=o.geometry.index,pos=o.geometry.attributes.position;
      tri+=(idx?idx.count:pos.count)/3*(o.isInstancedMesh?o.count:1);
    });
    out.blocks.push({name:k,label:WC.registry[k].label,drawcalls:dc,
      triangles:Math.round(tri),visible:g.visible});
  });
  out.totalDrawcalls=out.blocks.reduce(function(a,b){return a+b.drawcalls;},0);
  out.totalTriangles=out.blocks.reduce(function(a,b){return a+b.triangles;},0);
  return out;
}

})();
