// UV layout for EchoModel. Regenerate just this skin with node tools/assets.mjs --echo-only.
export function drawEcho(rect) {
  const tones = [0x161522,0x353142,0x544e61,0x756d7c,0x908b96,0xa7a6ad,0xbcbfc0,0xced3cf,0xe0e2d9,0xf2eee0];
  const cloth = [0x111921,0x19232e,0x263542,0x344653,0x475967,0x5d7179,0x79878a];
  const rust = 0xc76837, gold = 0xffb363;
  const colors = {...tones, x:0x0c0a12, w:0xf9fffc, m:0x321926, p:0x632f41, r:0x945364, t:0xe1cfb8};
  function rows(x,y,lines) {
    lines.forEach((line,j)=>[...line].forEach((ch,i)=>{
      if(ch!=='.') rect(x+i,y+j,1,1,colors[ch]);
    }));
  }
  // Shade each face separately, leaving darker seams at joints and soft, mottled planes.
  function box(u,v,w,h,d,base,palette=tones) {
    function face(x,y,a,b,shade) {
      for(let j=0;j<b;j++) for(let i=0;i<a;i++){
        const grain = Math.sin((i+x)*12.9898+(j+y)*78.233)*43758.5453;
        const fleck = grain-Math.floor(grain);
        const edge = (i===0 || j===b-1) ? -1 : (i===a-2 && j<b*.65 ? 1 : 0);
        const value = base+shade+edge+(fleck<.11?-1:fleck>.9?1:0);
        rect(x+i,y+j,1,1,palette[Math.min(palette.length-1,Math.max(0,value))]);
      }
    }
    face(u+d,v,w,d,1);
    face(u+d+w,v,w,d,-2);
    face(u,v+d,d,h,-1);
    face(u+d,v+d,w,h,0);
    face(u+d+w,v+d,d,h,-1);
    face(u+2*d+w,v+d,w,h,0);
  }

  box(0,0,14,11,13,7);
  box(56,0,12,1,11,7);
  rows(13,13,[
    '67887888788876',
    '78878888787887',
    '77889877889877',
    '65567888876556',
    '43223477432234',
    '20xxx0550xxx02',
    '1xxwxx44xxwxx1',
    '20xxx0330xxx02',
    '63203511530246',
    '75426366352457',
    '6453mttttm3456'
  ]);
  for(const x of [0,27]) rows(x,16,[
    '....5566.....','...54456.....','..54435......','..43324......','..3434.......','...335.......'
  ]);
  rows(44,14,['..56.','..45.','.54..','..56.','..45.','..45.']);
  box(96,18,2,4,4,5);
  rows(100,22,['52','43','32','31']);
  box(56,13,10,3,9,6);
  rows(65,22,['23pmmmmpr2','5433443345','5677777765']);
  box(96,0,10,7,5,1);
  rows(101,5,[
    'mpttptttpm',
    'mpmtxmxtpm',
    'pmxxxxxxmp',
    'rmxxxxxxmr',
    'pmxxxxxxmp',
    'mpmxmmxmpm',
    'mmprrrrpmm'
  ]);
  box(96,14,8,1,1,3);
  rows(97,15,['mttwtwtm']);

  box(0,26,16,14,9,6);
  box(52,26,10,12,7,5);
  box(88,26,7,8,7,5);
  rows(9,35,[
    '8877765445677788',
    '6789986556899876',
    '4655677887765564',
    '3445556776555443',
    '5666777887776665',
    '3455556776555543',
    '5556677887766555',
    '6445556776555446',
    '4656676776766564',
    '3544556776554453',
    '3455676886765543',
    '3344456776544433',
    '4333455665543334',
    '3443344554433443'
  ]);
  rows(35,36,[
    '5667765445677665','5788876446788875','5678876556788765',
    '4567875445787654','3456765445676543','3455664554665543','4455543443455544'
  ]);
  rows(59,37,['3456776543','4345665434','5345665435','4345665434','3456776543','4455665544']);
  box(0,50,6,1,2,7);
  box(18,50,2,10,1,7);
  box(26,50,2,2,1,7);
  box(36,48,7,6,7,7);
  box(66,48,5,5,5,5);

  // Frayed, desaturated facility uniform and an orange identification band.
  box(0,64,14,6,9,3,cloth);
  rect(0,73,46,2,cloth[1]);
  rect(0,74,46,1,cloth[4]);
  for(const x of [11,19,33,41]) rect(x,73,2,3,cloth[2]);
  rect(14,73,4,3,cloth[6]);
  rect(15,74,2,1,cloth[1]);
  box(74,64,7,10,7,3,cloth);
  rect(74,78,28,2,cloth[1]);
  for(const x of [76,82,85,91,94,99]) rect(x,77,1,4,cloth[2]);
  rect(75,73,5,1,rust);
  rect(88,73,5,1,rust);
  box(74,82,4,2,1,2,cloth);

  box(48,64,6,17,6,6);
  rect(48,78,24,2,tones[4]);
  box(104,64,5,17,5,6);
  box(34,82,5,4,3,6);
  rows(37,85,['56665','47874','56765','34543']);
  box(0,82,6,4,10,5);
  rows(10,92,['556665','454554','323233','212122']);
  box(0,98,5,17,5,6);
  box(22,98,4,17,4,6);
  for(const [x,y,h] of [[5,106,11],[26,104,13],[109,72,12]]) {
    rect(x,y,1,h,tones[4]);
    rect(x+1,y+1,1,h-2,tones[7]);
    rect(x+2,y+2,1,3,tones[6]);
    rect(x+3,y+5,1,4,tones[5]);
  }
  box(40,98,6,5,3,5);
  rows(43,101,['456654','565665','454554','545445','434343']);
  box(60,98,1,5,2,4);
  box(68,98,1,3,1,2);
  box(74,98,2,4,2,4);
  rect(68,101,4,1,tones[0]);
  box(86,98,6,4,6,2,cloth);
  rect(86,105,24,2,rust);
  rect(86,105,24,1,gold);
  box(86,110,5,3,1,6);
  rows(87,111,['88888','20212','66666']);
}
