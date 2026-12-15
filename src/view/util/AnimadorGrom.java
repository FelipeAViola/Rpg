package view.util;

import controller.*;
import model.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

/** Rig texturizado exclusivo de Grom. Nao avanca relogios, fisica, dano ou recompensas. */
public final class AnimadorGrom {
    private AnimadorGrom() { }
    private static final Color TEAL=new Color(96,240,216);
    public static Rectangle2D limites(MundoAcao.Inimigo i){double altura=!i.corpo.noChao&&i.grom.ataque()==CombateGrom.Ataque.SALTO?365:415;return new Rectangle2D.Double(i.corpo.centroX()-245,i.corpo.base()-altura,490,altura);}
    public static void desenhar(Graphics2D original,MundoAcao.Inimigo i,boolean sombra){
        CombateGrom b=i.grom;PoseGrom p=b.pose;double base=i.corpo.base(),x=i.corpo.centroX();
        if(b.estado()==CombateGrom.Estado.DERROTADO){
            Graphics2D restos=(Graphics2D)original.create();restos.translate(x,b.solo());
            restos.scale(i.direcao*PoseGrom.ESCALA,PoseGrom.ESCALA);
            peca(restos,4,25,-21,310,42,0,false);peca(restos,6,60,-20,58,40,.4,false);peca(restos,6,-50,-16,49,32,-.5,false);
            fragmentos(restos,p,0,b.duracaoMorte());fragmentos(restos,p,1,b.duracaoMorte());restos.dispose();return;
        }
        Graphics2D g=(Graphics2D)original.create();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if(sombra){double altura=Math.max(0,b.solo()-base),escala=Math.max(.55,1-altura/400);
            g.drawImage(Texturas.SOMBRA,(int)(x-155*escala),(int)b.solo()-5,(int)(310*escala),17,null);}
        g.translate(x,base);g.scale(i.direcao*PoseGrom.ESCALA,PoseGrom.ESCALA);
        // O terreno oclui pontas das garras apoiadas; a raiz permanece na borda fisica medida.
        if(i.corpo.noChao)g.clip(new Rectangle2D.Double(-320,-620,640,620));
        boolean morrendo=b.estado()==CombateGrom.Estado.MORRENDO;
        double morte=morrendo?b.tempo():0;
        if(morte>6.2){
            peca(g,4,25,-22,320,44,0,false);
            peca(g,6,65,-25,70,48,.45,false);peca(g,6,-50,-18,65,38,-.4,false);
        }else {
            // Galhos e braco posterior ficam atras. Texturas sobrepostas cobrem as juntas.
            peca(g,5,-37+p.troncoX,-173+p.troncoY,90,175,p.galhos-.35,false);
            braco(g,p,0,b,morte);
            Graphics2D tronco=(Graphics2D)g.create();tronco.translate(p.troncoX,p.troncoY-45);tronco.rotate(p.troncoAngulo);
            if(morte<5.3)peca(tronco,0,0,-55,148,175,0,true);
            if(morte<4.5)peca(tronco,1,-14,-174,252,160,p.cabecaAngulo,true);
            tronco.dispose();
            braco(g,p,1,b,morte);
            // Raizes nao recebem o deslocamento vertical do tronco. Apenas o salto move a base fisica.
            peca(g,4,0,-44,300,88,0,false);
            Graphics2D apoios=(Graphics2D)g.create();apoios.clip(new Rectangle2D.Double(-240,-100,480,100));
            for(int n=0;n<3;n++){
                double dx=0,levantar=0;
                if(p.deslocando&&n!=1){
                    double fase=(p.passada+n*.25)%1;
                    // 65% do ciclo plantado: deslocamento local cancela o avanco do corpo.
                    dx=fase<.65?28-fase*80:-24+(fase-.65)/.35*52;
                    levantar=fase<.65?0:Math.sin((fase-.65)/.35*Math.PI)*8;
                }
                peca(apoios,5,-85+n*72+dx,-17-levantar,65,35,1.1+p.raizes+n*.2,false);
            }
            apoios.dispose();
            if(b.fase()>=2||morrendo)rachaduras(g,b,p,morte);
        }
        if(morte>=4.5)fragmentos(g,p,1,morte);
        if(morte>=5.3)fragmentos(g,p,0,morte);
        Point2D core=new Point2D.Double(p.troncoX,-116+p.troncoY);
        float intensidade=(float)Math.max(0,Math.min(1,p.nucleo*.65));
        g.setComposite(AlphaComposite.SrcOver.derive(intensidade));
        int raio=b.vulneravel()?62:43;
        g.drawImage(Texturas.LUZ,(int)core.getX()-raio,(int)core.getY()-raio,raio*2,raio*2,null);
        g.setComposite(AlphaComposite.SrcOver);
        if(b.vulneravel()){
            g.setColor(new Color(166,255,232,210));g.setStroke(new BasicStroke(2));
            g.drawArc((int)core.getX()-34,(int)core.getY()-34,68,68,(int)(b.tempo()*100),270);
        }
        if(b.flash()>0){
            Color cor=b.elemento().equals("fisico")?new Color(199,167,112):EfeitosMagia.cor(b.elemento());
            for(int n=0;n<9;n++){double t=(.25-b.flash())*3,a=n*2.399;
                g.setColor(cor);g.fillRect((int)(core.getX()+Math.cos(a)*t*50),(int)(core.getY()+Math.sin(a)*t*35+t*t*25),3+n%3,3);}
        }
        if(morrendo){
            for(int n=0;n<10;n++){
                double t=Math.max(0,morte-1.1-n*.24),yy=Math.min(-8,-170+t*t*105),xx=(n%2==0?1:-1)*(35+t*18);
                if(t>0)peca(g,6,xx,yy,18+n%3*6,18+n%3*7,t*(n%2==0?1:-1),false);
            }
            if(morte>5.5){double t=morte-5.5;g.setColor(new Color(143,255,224,(int)Math.max(0,170-t*90)));
                for(int n=0;n<30;n++){double a=n*2.399,r=t*(40+n*5);g.fillOval((int)(core.getX()+Math.cos(a)*r),(int)(core.getY()+Math.sin(a)*r*.6),3,3);}}
        }
        g.dispose();
    }
    /** Fragmentos usam os pixels da cabeca/tronco, sem fade ou explosao substituindo a anatomia. */
    private static void fragmentos(Graphics2D original,PoseGrom p,int parte,double morte){
        double t=Math.max(0,morte-(parte==1?4.5:5.3));
        double w=parte==1?252:148,h=parte==1?160:175;
        AffineTransform transform=new AffineTransform();transform.translate(p.troncoX,p.troncoY-45);transform.rotate(p.troncoAngulo);
        transform.translate(parte==1?-14:0,parte==1?-174:-55);if(parte==1)transform.rotate(p.cabecaAngulo);
        for(int n=0;n<9;n++){
            Point2D origem=transform.transform(new Point2D.Double(w/2-(n%3+.5)*w/3,(n/3+.5)*h/3-h/2),null);
            double xx=origem.getX()+(n%3-1)*t*16,yy=Math.min(-h/6,origem.getY()+t*t*140);
            Graphics2D g=(Graphics2D)original.create();g.translate(xx,yy);
            g.rotate(p.troncoAngulo+(parte==1?p.cabecaAngulo:0)+(n%2==0?1:-1)*t*.35);g.scale(-1,1);
            g.drawImage(Texturas.FRAGMENTOS[parte][n],(int)(-w/6),(int)(-h/6),(int)Math.ceil(w/3),(int)Math.ceil(h/3),null);g.dispose();
        }
    }
    private static void braco(Graphics2D g,PoseGrom p,int lado,CombateGrom b,double morte){
        Point2D s=p.ombro[lado],e=p.cotovelo[lado],h=p.mao[lado];
        double cair=morte>3.5?Math.min(85,(morte-3.5)*(morte-3.5)*24)*(lado==0?.35:1):0;
        Graphics2D braco=(Graphics2D)g.create();braco.translate(0,cair);
        elo(braco,2,s,e,lado==0?66:78);elo(braco,3,e,h,lado==0?66:81);
        // A placa do ombro e a folhagem cobrem as extremidades das duas texturas.
        peca(braco,6,s.getX(),s.getY()+5,lado==0?55:66,52,.12*(lado==0?-1:1),false);
        braco.dispose();
    }
    private static void elo(Graphics2D original,int textura,Point2D a,Point2D b,double largura){
        Graphics2D g=(Graphics2D)original.create();g.translate(a.getX(),a.getY());
        g.rotate(Math.atan2(b.getY()-a.getY(),b.getX()-a.getX())-Math.PI/2);
        peca(g,textura,0,a.distance(b)/2,largura,a.distance(b)+25,0,false);g.dispose();
    }
    private static void peca(Graphics2D original,int n,double x,double y,double w,double h,double angulo,boolean espelhar){
        BufferedImage b=Texturas.PARTES[n];Graphics2D g=(Graphics2D)original.create();
        g.translate(x,y);g.rotate(angulo);g.scale(espelhar?-1:1,1);
        g.drawImage(b,(int)(-w/2),(int)(-h/2),(int)Math.ceil(w),(int)Math.ceil(h),null);g.dispose();
    }
    private static void rachaduras(Graphics2D g,CombateGrom b,PoseGrom p,double morte){
        g.setColor(new Color(116,245,214,b.fase()==3||morte>0?190:95));g.setStroke(new BasicStroke(b.fase()==3?2:1));
        for(int n=0;n<(b.fase()==3||morte>0?7:3);n++){
            double x=-49+n*16+p.troncoX,y=-151+n%3*22+p.troncoY;
            Path2D linha=new Path2D.Double();linha.moveTo(x,y);linha.lineTo(x+8,y+14);linha.lineTo(x+1,y+22);linha.lineTo(x+13,y+37);g.draw(linha);
        }
    }
    public static void arena(Graphics2D original,MundoAcao.Inimigo i,boolean debug){
        CombateGrom b=i.grom;Graphics2D g=(Graphics2D)original.create();double solo=b.solo();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if((b.ataque()==CombateGrom.Ataque.SALTO||b.ataque()==CombateGrom.Ataque.ESMAGAMENTO||b.ataque()==CombateGrom.Ataque.DUAS_MAOS)
                &&(b.estado()==CombateGrom.Estado.PREPARANDO||b.estado()==CombateGrom.Estado.EXECUTANDO)){
            double x=b.ataque()==CombateGrom.Ataque.SALTO?b.alvoX():i.corpo.centroX()+i.direcao*138*PoseGrom.ESCALA;
            double w=b.ataque()==CombateGrom.Ataque.SALTO?200:110;
            g.setColor(new Color(243,168,97,65));g.fill(new Ellipse2D.Double(x-w/2,solo-7,w,12));
            g.setColor(new Color(255,195,119,200));g.draw(new Ellipse2D.Double(x-w/2,solo-7,w,12));
        }
        for(CombateGrom.Raiz r:b.raizes()){
            if(r.idade<r.espera){g.setColor(new Color(104,237,187,160));g.setStroke(new BasicStroke(2));
                Path2D fenda=new Path2D.Double();fenda.moveTo(r.x-r.largura/2,solo);fenda.lineTo(r.x-8,solo-5);fenda.lineTo(r.x+3,solo+1);fenda.lineTo(r.x+r.largura/2,solo-3);g.draw(fenda);
            }else {
                double h=92*r.crescimento();
                int quadro=r.idade<r.espera+.15?0:r.idade>r.total-.3?2:1;
                AtlasGromEfeitos.desenhar(g,quadro,r.x,solo,r.largura,h);
                if(r.ativa()){g.setColor(new Color(120,245,208,170));g.drawLine((int)r.x,(int)solo-4,(int)r.x+6,(int)(solo-h*.7));}
            }
            if(debug){g.setColor(Color.RED);g.draw(r.caixa(solo));}
        }
        for(CombateGrom.Flor f:b.flores()){
            double crescimento=Math.min(1,f.idade/.8)*(f.viva()?1:Math.max(0,1-f.destruicao/.65));
            double abertura=Math.max(0,Math.min(1,(f.idade-.5)/.5));
            AtlasGromEfeitos.desenhar(g,abertura<.5?4:5,f.x,solo,(34+18*abertura)*crescimento,68*crescimento);
            if(f.tiro<.6&&f.viva()){g.setColor(TEAL);g.fillOval((int)f.x-3,(int)solo-44,6,6);}
            if(debug){g.setColor(Color.ORANGE);g.draw(new Rectangle2D.Double(f.x-24,solo-65,48,65));}
        }
        g.dispose();
    }
    public static void efeito(Graphics2D original,MundoAcao.Efeito e){
        Graphics2D g=(Graphics2D)original.create();double t=1-e.vida/e.total;
        if(e.tipo.equals("grom-impacto")||e.tipo.equals("grom-raiz"))AtlasGromEfeitos.desenhar(g,6,e.x,e.y+2,105+t*25,18*(1-t*.3));
        for(int n=0;n<18;n++){
            double a=n*2.399,dist=t*(25+n*3),x=e.x+Math.cos(a)*dist,y=e.y-Math.sin(Math.PI*t)*(15+n*2);
            g.setColor(n%3==0?new Color(124,164,85,(int)(180*(1-t))):new Color(132,118,85,(int)(190*(1-t))));
            if(n%3==0)g.fill(new Ellipse2D.Double(x,y,6,3));else g.fillRect((int)x,(int)y,3+n%4,3);
        }
        g.dispose();
    }
    public static void depurar(Graphics2D original,MundoAcao.Inimigo i){
        CombateGrom b=i.grom;Graphics2D g=(Graphics2D)original.create();g.setStroke(new BasicStroke(1));
        g.setColor(Color.GREEN);g.draw(new Line2D.Double(0,b.solo(),1500,b.solo()));
        g.setColor(Color.YELLOW);g.draw(limites(i));g.draw(new Line2D.Double(i.corpo.centroX()-7,i.corpo.base(),i.corpo.centroX()+7,i.corpo.base()));
        g.setColor(Color.CYAN);g.draw(b.hurtbox());g.setColor(Color.BLUE);g.draw(b.solido());g.setColor(Color.ORANGE);g.draw(b.nucleo());
        for(int n=0;n<2;n++){g.setColor(b.ofensivo()?Color.RED:Color.PINK);g.draw(b.garra(n));
            Point2D s=b.pose.mundo(b.pose.ombro[n],i.corpo,i.direcao),e=b.pose.mundo(b.pose.cotovelo[n],i.corpo,i.direcao),h=b.pose.mundo(b.pose.mao[n],i.corpo,i.direcao);
            g.draw(new Line2D.Double(s,e));g.draw(new Line2D.Double(e,h));}
        g.setFont(new Font(Font.MONOSPACED,Font.BOLD,11));g.setColor(Color.WHITE);
        g.drawString(b.estado()+" / "+b.ataque()+String.format(java.util.Locale.ROOT," %.2fs fase %d base %.1f",b.tempo(),b.fase(),i.corpo.base()),(float)(i.corpo.centroX()-200),(float)(b.solo()+25));g.dispose();
    }
    private static final class Texturas {
        static final BufferedImage[] PARTES=carregar();
        static final BufferedImage[][] FRAGMENTOS=fragmentar();
        static final BufferedImage LUZ=luz(),SOMBRA=sombra();
        static BufferedImage[] carregar(){
            AtlasGromEfeitos.preparar(); // Tambem aquece os poderes no despertar, antes do primeiro ataque.
            BufferedImage atlas=AssetManager.get("grom/partes.png");BufferedImage[] partes=new BufferedImage[8];
            for(int n=0;n<8;n++){
                int x0=n%4*atlas.getWidth()/4,x1=(n%4+1)*atlas.getWidth()/4,y0=n/4*atlas.getHeight()/2,y1=(n/4+1)*atlas.getHeight()/2;
                int minX=x1,minY=y1,maxX=x0,maxY=y0;
                for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++)if((atlas.getRGB(x,y)>>>24)>=64){minX=Math.min(minX,x);maxX=Math.max(maxX,x);minY=Math.min(minY,y);maxY=Math.max(maxY,y);}
                // Copia pre-multiplicada e reduzida uma unica vez, evitando amostrar o atlas gigante por membro.
                int w=maxX-minX+1,h=maxY-minY+1;
                double escala=Math.min(1,360.0/Math.max(w,h));
                BufferedImage b=new BufferedImage((int)Math.ceil(w*escala),(int)Math.ceil(h*escala),BufferedImage.TYPE_INT_ARGB_PRE);
                Graphics2D g=b.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(atlas,0,0,b.getWidth(),b.getHeight(),minX,minY,maxX+1,maxY+1,null);g.dispose();partes[n]=b;
            }return partes;
        }
        static BufferedImage luz(){BufferedImage b=new BufferedImage(128,128,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=b.createGraphics();
            g.setPaint(new RadialGradientPaint(64,64,64,new float[]{0,.3f,1},new Color[]{new Color(153,255,230,150),new Color(65,211,189,70),new Color(41,190,170,0)}));g.fillOval(0,0,128,128);g.dispose();return b;}
        static BufferedImage sombra(){BufferedImage b=new BufferedImage(256,24,BufferedImage.TYPE_INT_ARGB_PRE);Graphics2D g=b.createGraphics();g.scale(1,24.0/256);
            g.setPaint(new RadialGradientPaint(128,128,128,new float[]{0,.5f,1},new Color[]{new Color(0,0,0,110),new Color(0,0,0,55),new Color(0,0,0,0)}));g.fillOval(0,0,256,256);g.dispose();return b;}
        static BufferedImage[][] fragmentar(){
            BufferedImage[][] resultado=new BufferedImage[2][9];
            for(int parte=0;parte<2;parte++)for(int n=0;n<9;n++){
                BufferedImage b=PARTES[parte];int x=n%3*b.getWidth()/3,x1=(n%3+1)*b.getWidth()/3,y=n/3*b.getHeight()/3,y1=(n/3+1)*b.getHeight()/3;
                resultado[parte][n]=b.getSubimage(x,y,x1-x,y1-y);
            }return resultado;
        }
    }
}
