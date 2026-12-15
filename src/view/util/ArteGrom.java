package view.util;

import controller.MundoAcao;
import model.CorpoPlataforma;
import model.RegiaoEldoria;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

/** A raiz visivel, e nao o retangulo transparente do atlas, apoia na base fisica. */
public final class ArteGrom {
    private static final int ALPHA_CONTATO=64;
    private ArteGrom() { }

    /** Metadados em pixels do atlas. Todos os quadros compartilham a mesma escala. */
    public record Quadro(int x,int y,int largura,int altura,
                         int opacoX,int opacoY,int opacoLargura,int opacoAltura,
                         double ancoraX,double ancoraY,double larguraRaizes) { }

    public static int quadroAtual(MundoAcao.Inimigo i) {
        if(!i.vivo())return i.morte<.7?5:7;
        if(i.transicaoFase>0)return 4;
        if(i.investida>0)return 5;
        if(i.estado==MundoAcao.EstadoIA.PREPARACAO)return switch(i.poder()){
            case 0 -> 2;case 2 -> 5;case 3,4 -> 4;default -> 6;
        };
        if(i.golpeVisual>0)return i.poder()==0?3:i.poder()==3?4:6;
        return Math.abs(i.corpo.vx)>5?(int)(i.animacao*3)%2:0;
    }
    public static Quadro quadro(int indice) { return Quadros.DADOS[indice]; }
    private static double respiracao(MundoAcao.Inimigo i) {
        // Dilatacao discreta em torno do contato: a raiz em y=0 nunca sobe.
        return i.vivo()?1+Math.sin(i.animacao*2)*.004:1;
    }

    public static void desenhar(Graphics2D original,MundoAcao.Inimigo i) {
        if(i.grom!=null){AnimadorGrom.desenhar(original,i,true);return;}
        Quadro q=quadro(quadroAtual(i));
        if(i.corpo.noChao) {
            double largura=q.larguraRaizes()*Quadros.ESCALA_X;
            AffineTransform sombra=new AffineTransform();
            sombra.translate(i.corpo.centroX()-largura/2,i.corpo.base()-5);
            sombra.scale(largura/Quadros.SOMBRA.getWidth(),14.0/Quadros.SOMBRA.getHeight());
            original.drawImage(Quadros.SOMBRA,sombra,null);
        }
        desenharSprite(original,i);
        if(i.vivo()&&i.estado==MundoAcao.EstadoIA.RECUPERACAO&&i.tempo<.9&&i.investida<=0){
            Graphics2D g=(Graphics2D)original.create();
            g.setColor(new Color(119,255,235,95));g.setStroke(new BasicStroke(2));
            g.draw(new Ellipse2D.Double(i.corpo.centroX()-34,i.corpo.base()-205,68,62));g.dispose();
        }
    }

    /** Mesmo desenho sem sombra/indicadores, para verificar os pixels de contato isoladamente. */
    public static void desenharSprite(Graphics2D original,MundoAcao.Inimigo i) {
        if(i.grom!=null){AnimadorGrom.desenhar(original,i,false);return;}
        int indice=quadroAtual(i);Quadro q=quadro(indice);
        Graphics2D g=(Graphics2D)original.create();
        g.translate(i.corpo.centroX(),i.corpo.base());g.scale(-i.direcao,1);
        if(!i.vivo())g.setComposite(AlphaComposite.SrcOver.derive((float)Math.max(0,1-Math.max(0,i.morte-2)/2)));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.scale(Quadros.ESCALA_X,Quadros.ESCALA_Y*respiracao(i));
        g.translate(-q.ancoraX(),-q.ancoraY());g.drawImage(Quadros.IMAGENS[indice],0,0,null);g.dispose();
    }

    public static Rectangle2D limitesSprite(MundoAcao.Inimigo i) {
        if(i.grom!=null)return AnimadorGrom.limites(i);
        Quadro q=quadro(quadroAtual(i));
        double x0=(q.opacoX()-q.ancoraX())*Quadros.ESCALA_X;
        double x1=(q.opacoX()+q.opacoLargura()-q.ancoraX())*Quadros.ESCALA_X;
        return new Rectangle2D.Double(i.corpo.centroX()+(i.direcao>0?-x1:x0),
                i.corpo.base()+(q.opacoY()-q.ancoraY())*Quadros.ESCALA_Y*respiracao(i),
                x1-x0,q.opacoAltura()*Quadros.ESCALA_Y*respiracao(i));
    }

    /** F3 / -Decos.debug.grom=true. Observacao apenas: nao corrige nem altera a fisica. */
    public static void desenharDepuracao(Graphics2D original,MundoAcao.Inimigo i,RegiaoEldoria.Mapa mapa) {
        if(i.grom!=null){AnimadorGrom.depurar(original,i);return;}
        Graphics2D g=(Graphics2D)original.create();
        g.setStroke(new BasicStroke(1));g.setFont(new Font(Font.MONOSPACED,Font.BOLD,11));
        double x=i.corpo.centroX(),base=i.corpo.base();
        g.setColor(new Color(100,255,135));
        for(CorpoPlataforma.Bloco b:mapa.blocos())if(!b.atravessavel()
                &&x>=b.x()&&x<=b.x()+b.largura()&&b.y()>=base-1) {
            g.draw(new Line2D.Double(Math.max(b.x(),x-230),b.y(),Math.min(b.x()+b.largura(),x+230),b.y()));
            g.drawString("solo Y="+b.y(),(float)(x-225),(float)(b.y()+19));break;
        }
        Rectangle2D sprite=limitesSprite(i);
        g.setColor(new Color(255,220,90));g.draw(sprite);
        g.drawString("sprite q="+quadroAtual(i),(float)sprite.getX(),(float)(sprite.getY()-5));
        g.draw(new Line2D.Double(x-7,base,x+7,base));g.draw(new Line2D.Double(x,base-7,x,base+7));
        g.fill(new Ellipse2D.Double(x-2,base-2,4,4));
        g.drawString("ancora/base="+String.format(java.util.Locale.ROOT,"%.2f",base),(float)(x+9),(float)(base-9));
        g.setColor(new Color(255,95,120));g.draw(i.corpo.forma());
        g.drawString("hit/hurt atual",(float)i.corpo.x,(float)(i.corpo.y-4));
        g.setColor(Color.CYAN);g.fill(new Ellipse2D.Double(x-3,i.corpo.y+i.corpo.altura/2-3,6,6));
        g.drawString(String.format(java.util.Locale.ROOT,"fisica x=%.1f y=%.1f",i.corpo.x,i.corpo.y),
                (float)(x-65),(float)(base+35));g.dispose();
    }

    private static final class Quadros {
        static final BufferedImage ATLAS=AssetManager.get("ecos-v5/grom.png");
        static final double ESCALA_X=360.0/(ATLAS.getWidth()/4.0-4);
        static final double ESCALA_Y=338.0/(ATLAS.getHeight()/2.0-4);
        static final BufferedImage[] IMAGENS=new BufferedImage[8];
        static final Quadro[] DADOS=carregar();
        static final BufferedImage SOMBRA=sombra();
        private static Quadro[] carregar() {
            Quadro[] dados=new Quadro[8];
            for(int n=0;n<8;n++) {
                // Fronteiras proporcionais incluem os pixels restantes das dimensoes impares.
                int x=(n%4)*ATLAS.getWidth()/4,fimX=(n%4+1)*ATLAS.getWidth()/4;
                int y=(n/4)*ATLAS.getHeight()/2,fimY=(n/4+1)*ATLAS.getHeight()/2;
                BufferedImage imagem=ATLAS.getSubimage(x,y,fimX-x,fimY-y);IMAGENS[n]=imagem;
                int minX=imagem.getWidth(),minY=imagem.getHeight(),maxX=-1,maxY=-1;
                for(int py=0;py<imagem.getHeight();py++)for(int px=0;px<imagem.getWidth();px++)
                    if((imagem.getRGB(px,py)>>>24)>=ALPHA_CONTATO) {
                        minX=Math.min(minX,px);maxX=Math.max(maxX,px);minY=Math.min(minY,py);maxY=Math.max(maxY,py);
                    }
                if(maxY<0)throw new IllegalStateException("Grom: quadro vazio "+n);
                int raizX=imagem.getWidth(),raizFim=-1;
                for(int py=Math.max(minY,maxY-24);py<=maxY;py++)for(int px=minX;px<=maxX;px++)
                    if((imagem.getRGB(px,py)>>>24)>=ALPHA_CONTATO){raizX=Math.min(raizX,px);raizFim=Math.max(raizFim,px);}
                dados[n]=new Quadro(x,y,imagem.getWidth(),imagem.getHeight(),minX,minY,maxX-minX+1,maxY-minY+1,
                        imagem.getWidth()/2.0,maxY+1,raizFim-raizX+1);
            }
            return dados;
        }
        private static BufferedImage sombra() {
            BufferedImage b=new BufferedImage(256,32,BufferedImage.TYPE_INT_ARGB);
            Graphics2D g=b.createGraphics();g.scale(1,32.0/256);
            g.setPaint(new RadialGradientPaint(128,128,128,new float[]{0,.55f,1},
                    new Color[]{new Color(0,0,0,90),new Color(0,0,0,42),new Color(0,0,0,0)}));
            g.fillOval(0,0,256,256);g.dispose();return b;
        }
    }
}
