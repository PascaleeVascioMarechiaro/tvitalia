"""Riduce il Titillium Web (licenza OFL, @fontsource/titillium-web) ai soli caratteri che servono e lo mette in titillium.css."""
import base64,sys
from fontTools.ttLib import TTFont
from fontTools import subset
U=list(range(0x20,0x7f))+list(range(0xa0,0x180))+[0x2013,0x2014,0x2018,0x2019,0x201c,0x201d,0x2022,0x2026,0x20ac]
out=''
for w in(200,400,600):
    f=TTFont(f'{sys.argv[1]}/titillium-web-latin-{w}-normal.woff2'); o=subset.Options(); s=subset.Subsetter(o); s.populate(unicodes=U); s.subset(f); f.flavor='woff'; f.save('/tmp/t.woff'); b=base64.b64encode(open('/tmp/t.woff','rb').read()).decode(); print(w,len(b))
    out+="@font-face{font-family:Titillium;font-weight:%d;font-style:normal;src:url(data:application/font-woff;base64,%s) format('woff')}\n"%(w,b)
open('caratteri/titillium.css','w').write(out)
