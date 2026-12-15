package view.util;

import model.CorpoPlataforma;
import model.RegiaoEldoria;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;

/** Camadas de arte. O desenho nunca substitui as superficies de colisao. */
public final class CenarioRaizes {
    private static final BufferedImage[] ARVORES = new BufferedImage[4];
    private static final java.util.Map<Integer,BufferedImage> TERRENOS = new java.util.LinkedHashMap<>(4,.75f,true) {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<Integer,BufferedImage> antiga){return size()>3;}
    };
    private static final Color TINTA_CANAIS=new Color(26,77,96,53);
    private static final BufferedImage NEBLINA=criarNeblina();
    private CenarioRaizes() { }

    public static void fundo(Graphics2D g, RegiaoEldoria.Mapa mapa, double camera, double tempo) {
        fundo(g,mapa,camera,tempo,true);
    }
    public static void fundo(Graphics2D g, RegiaoEldoria.Mapa mapa, double camera, double tempo,boolean efeitos) {
        if (mapa.tema().equals("caverna")) {
            ArteEcos.fundo(g, mapa, camera, tempo);
            g.setPaint(new GradientPaint(0,0,new Color(11,18,32,160),0,600,new Color(31,74,85,30)));
            g.fillRect(0,0,960,600);
            return;
        }
        if(mapa.id()>=6){
            BufferedImage fundo=AssetManager.escalado("ecos-v4/"+mapa.tema()+".jpg",1440,810);
            int deslocamento=-(int)(camera*480/Math.max(1,mapa.largura()-960));
            g.drawImage(fundo,deslocamento,-65,null);
            if(efeitos)neblina(g,camera,tempo,420,.07f);
            return;
        }
        BufferedImage fundo = AssetManager.escalado("ecos-v2/floresta-distante.png",1600,900);
        int deslocamento = -(int)(camera * .13);
        Composite composicao=g.getComposite();g.setComposite(AlphaComposite.Src);
        g.drawImage(fundo,deslocamento,-115,null);g.setComposite(composicao);
        if (deslocamento + 1600 < 960) g.drawImage(fundo,deslocamento+1600,-115,null);
        // Arvores intermediarias se movem a outra velocidade, independentemente do matte distante.
        for (int i = -1; i < 4; i++) {
            int pos = i * 430 - (int)(camera * .48) % 430;
            if(pos+300<0||pos>960)continue;
            Graphics2D camada = (Graphics2D)g.create();
            camada.setComposite(AlphaComposite.SrcOver.derive(.54f));
            camada.drawImage(arvore(Math.floorMod(i,4)),pos,0,null); camada.dispose();
        }
        if (mapa.tema().equals("vila")) {
            // Conserva as casas funcionais do capitulo, com uma camada de luz adicional.
            for (int i = 0; i < 5; i++) casa(g,180+i*430-(int)camera,350);
        }
        if(mapa.id()==5){g.setColor(TINTA_CANAIS);g.fillRect(0,0,960,600);}
        if(efeitos)for (int i = 0; i < 34; i++) {
            double a = tempo*.65+i*2.3;
            int x = Math.floorMod((int)(i*113-camera*.65+Math.sin(a)*25),1000);
            int y = 150+(int)(Math.sin(a*.6)*44)+i*37%340;
            int alpha = 70+(int)(Math.sin(a*1.4)*50);
            g.setColor(new Color(202,229,151,alpha/3));g.fillOval(x-5,y-5,12,12);
            g.setColor(new Color(239,232,162,alpha));g.fillOval(x,y,2,2);
        }
        if(efeitos)neblina(g,camera,tempo,350,.05f);
    }

    private static BufferedImage arvore(int indice) {
        if (ARVORES[indice] != null) return ARVORES[indice];
        BufferedImage imagem = new BufferedImage(300,600,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = imagem.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        Random r = new Random(91+indice);
        Path2D tronco = new Path2D.Double();
        tronco.moveTo(55,570);tronco.curveTo(145,440,108,220,115,-50);
        tronco.lineTo(165,-50);tronco.curveTo(130,220,151,440,225,580);tronco.closePath();
        g.setPaint(new GradientPaint(80,0,new Color(13,29,30),190,0,new Color(42,62,53)));
        g.fill(tronco);
        g.setClip(tronco);
        for(int i=0;i<130;i++){
            int x=80+r.nextInt(120),y=r.nextInt(580);
            g.setColor(new Color(106,121,81,20+r.nextInt(30)));
            g.setStroke(new BasicStroke(1+r.nextInt(3)));g.draw(new QuadCurve2D.Double(x,y,x-9,y+30,x+3,y+72));
        }
        g.setClip(null);
        for(int i=0;i<9;i++){
            int y=35+i*38, sinal=i%2==0?-1:1;
            g.setColor(new Color(22,43,39));g.setStroke(new BasicStroke(15-i));
            g.draw(new QuadCurve2D.Double(145,y+60,145+sinal*58,y+28,145+sinal*130,y-38));
            for(int k=0;k<13;k++){
                int x=145+sinal*(25+r.nextInt(115)),py=y-40+r.nextInt(70);
                g.setColor(new Color(28+r.nextInt(14),61+r.nextInt(15),48+r.nextInt(9),180));
                g.fillOval(x,py,22+r.nextInt(28),8+r.nextInt(12));
            }
        }
        g.dispose();ARVORES[indice]=imagem;return imagem;
    }

    public static void terreno(Graphics2D g,RegiaoEldoria.Mapa mapa,double tempo) {
        BufferedImage terreno=TERRENOS.get(mapa.id());
        if(terreno==null){
            terreno=new BufferedImage(mapa.largura(),650,BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D estatico=terreno.createGraphics();AssetManager.preparar(estatico);
            desenharTerreno(estatico,mapa,0);estatico.dispose();TERRENOS.put(mapa.id(),terreno);
        }
        Rectangle visivel=g.getClipBounds();
        int inicio=visivel==null?0:Math.max(0,visivel.x-2);
        int fim=visivel==null?mapa.largura():Math.min(mapa.largura(),visivel.x+visivel.width+2);
        if(fim>inicio)g.drawImage(terreno,inicio,0,fim,650,inicio,0,fim,650,null);
    }

    private static void desenharTerreno(Graphics2D g,RegiaoEldoria.Mapa mapa,double tempo) {
        boolean caverna=mapa.tema().equals("caverna")||mapa.id()==5||mapa.id()==6;
        boolean arquivo=mapa.id()==7;
        for(CorpoPlataforma.Bloco b:mapa.blocos()){
            int x=(int)b.x(),y=(int)b.y(),w=(int)b.largura(),h=(int)b.altura();
            Color pedra=arquivo?new Color(74,58,74):caverna?new Color(52,71,81):new Color(55,67,65);
            g.setPaint(new GradientPaint(0,y,pedra,0,y+Math.max(40,h),new Color(19,30,35)));
            g.fillRect(x,y,w,h);
            Random r=new Random((long)x*17+y);
            Shape recorteAnterior=g.getClip();g.clip(b.forma());
            for(int py=y;py<y+h;py+=19)for(int px=x-30;px<x+w;px+=34){
                int offset=(py/19%2)*15;
                g.setColor(new Color(89,99,91,35+r.nextInt(55)));g.fillRoundRect(px+offset,py+2,30,15,5,5);
                g.setColor(new Color(8,20,26,100));g.drawLine(px+offset,py+17,px+offset+29,py+17);
            }
            g.setClip(recorteAnterior);
            g.setColor(arquivo?new Color(151,122,140):caverna?new Color(135,164,162):new Color(100,140,94));g.fillRect(x,y,w,3);
            for(int px=x+3;px<x+w;px+=11){
                int comprimento=3+r.nextInt(8);
                g.setColor(caverna?new Color(60,91,91):new Color(49,78,60));g.fillOval(px,y+1,15,comprimento);
                if(!caverna&&!arquivo){
                    g.setColor(new Color(109,137,82,190));g.fillRect(px+2,y-1,4,2);g.fillRect(px+7,y+2,3,2);
                    g.setColor(new Color(130,160,91,170));g.drawLine(px,y-1,px+3,y-4-r.nextInt(5));
                }
            }
            if(b.atravessavel()&&!arquivo&&mapa.id()!=6) {
                // Raizes e lianas decoram o apoio; a plataforma continua atravessavel.
                g.setColor(new Color(65,67,48,180));g.setStroke(new BasicStroke(6));
                g.draw(new QuadCurve2D.Double(x+w*.25,y+h,x+w*.30,y+55,x+w*.15,y+80));
                g.setStroke(new BasicStroke(2));
                for(int k=0;k<4;k++){int px=x+17+k*(w-34)/4;g.setColor(new Color(54,96,67));g.draw(new QuadCurve2D.Double(px,y+8,px+Math.sin(tempo+k)*5,y+36,px-4,y+55+k*3));}
            }else if(b.atravessavel()){
                g.setColor(pedra.darker());g.fillRect(x+17,y+h,8,19);g.fillRect(x+w-25,y+h,8,19);
            }
        }
        if(mapa.id()>=3&&mapa.id()<=5)for(int x=430;x<mapa.largura();x+=780)arco(g,x,500);
        if(mapa.id()==2)for(int i=0;i<22;i++){
            int x=30+i*127;g.setColor(new Color(86,145,166,50));g.fillOval(x-20,447,65,60);
            g.setColor(new Color(91,158,179));g.fillPolygon(new int[]{x,x+9,x+20,x+14},new int[]{500,458,482,500},4);
            g.setColor(new Color(189,231,234));g.drawLine(x+9,460,x+12,493);
        }
    }

    private static void arco(Graphics2D g,int x,int base) {
        g.setColor(new Color(41,57,59));g.fillRect(x,base-155,27,155);g.fillRect(x+162,base-155,27,155);
        g.setStroke(new BasicStroke(27));g.drawArc(x+13,base-250,162,180,0,180);
        g.setColor(new Color(111,130,107));g.setStroke(new BasicStroke(2));g.drawArc(x+12,base-250,162,180,10,160);
        for(int angulo=12;angulo<175;angulo+=17){
            double a=Math.toRadians(angulo);int px=x+94+(int)(Math.cos(a)*81),py=base-160-(int)(Math.sin(a)*90);
            g.setColor(new Color(20,35,38));g.setStroke(new BasicStroke(2));g.drawLine(px-(int)(Math.cos(a)*12),py+(int)(Math.sin(a)*12),px+(int)(Math.cos(a)*12),py-(int)(Math.sin(a)*12));
        }
        for(int j=0;j<7;j++){g.setColor(new Color(18,35,39));g.drawLine(x,base-j*23,x+27,base-j*23);}
        g.setColor(new Color(59,91,61));for(int j=0;j<12;j++)g.fillOval(x-3+j*15,base-173-(int)(Math.sin(j*.28)*75),22,9);
    }
    private static void casa(Graphics2D g,int x,int y){
        g.setColor(new Color(68,68,66));g.fillRoundRect(x,y,200,150,5,5);
        g.setColor(new Color(34,44,51));g.fillPolygon(new int[]{x-18,x+98,x+216},new int[]{y,y-84,y},3);
        g.setColor(new Color(116,110,89));g.setStroke(new BasicStroke(4));g.drawLine(x-18,y,x+98,y-84);g.drawLine(x+98,y-84,x+216,y);
        for(int k=0;k<4;k++){g.setColor(new Color(47,49,46));g.fillRect(x+9+k*59,y,7,150);}
        g.setColor(new Color(20,28,31));g.fillRoundRect(x+77,y+58,45,92,20,20);
        for(int k=0;k<2;k++){
            int px=x+26+k*121;g.setColor(new Color(245,184,89,25));g.fillOval(px-25,y+5,75,92);
            g.setColor(new Color(239,189,106));g.fillRoundRect(px,y+34,27,38,8,8);g.setColor(new Color(73,68,48));g.drawLine(px+13,y+34,px+13,y+72);g.drawLine(px,y+53,px+27,y+53);
        }
    }
    public static void frente(Graphics2D g,double camera,double tempo){
        for(int i=-1;i<15;i++){
            int x=i*91-(int)(camera*1.04)%91;
            g.setColor(new Color(16,36,34,145));g.setStroke(new BasicStroke(2));
            int base=548+i%3*11;
            for(int k=0;k<5;k++){int dx=(k-2)*6;g.draw(new QuadCurve2D.Double(x,base,x+dx,base-20,x+dx*2+Math.sin(tempo+i)*2,base-30-Math.abs(dx)));}
        }
        neblina(g,camera,tempo,493,.09f);
    }
    private static void neblina(Graphics2D g,double camera,double tempo,int y,float alpha){
        Composite anterior=g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
        int deslocamento=(int)(camera*.22+tempo*9)%460;
        for(int i=-1;i<3;i++){
            int x=i*460-deslocamento;
            if(x+620>0&&x<960)g.drawImage(NEBLINA,x,y,null);
        }
        g.setComposite(anterior);
    }
    private static BufferedImage criarNeblina(){
        BufferedImage textura=new BufferedImage(620,76,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=textura.createGraphics();
        g.setPaint(new GradientPaint(0,0,new Color(173,212,200,0),0,42,new Color(173,212,200,170),true));
        g.fillOval(0,0,620,76);g.dispose();
        return textura;
    }
}
