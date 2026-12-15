package view.util;

import controller.MundoAcao;
import java.awt.*;
import java.awt.geom.*;

/** Arte original por partes. Acabamento procedural provisorio, ancora fixa nos pes. */
public final class ArteVegetal {
    private ArteVegetal() { }
    public static void desenhar(Graphics2D original, MundoAcao.Inimigo i) {
        if(i.tipo.equals("soldado")) {
            AnimadorSoldadoRaizes.obter(i).desenhar(original,i);return;
        }
        Graphics2D g=(Graphics2D)original.create();
        g.translate(i.corpo.centroX(),i.corpo.base());
        g.scale(i.direcao,1);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        boolean pesado=i.tipo.equals("escudo"), flor=i.tipo.equals("flor");
        double escala=pesado?1.22:1;
        g.scale(escala,escala);
        if(!i.vivo()) {
            double t=Math.min(1,i.morte);
            g.setComposite(AlphaComposite.SrcOver.derive((float)(1-t)));
            g.scale(1,1-t*.8);
            for(int k=0;k<15;k++) folha(g,(int)(Math.sin(k*2.4)*(12+t*45)),(int)(-40+t*30+Math.cos(k)*25),k);
        }
        double passo=Math.abs(i.corpo.vx)>5?Math.sin(i.animacao*Math.max(5,Math.abs(i.corpo.vx)/12))*7:0;
        double respirar=Math.sin(i.animacao*2.8)*1.2;
        double carga=i.estado==MundoAcao.EstadoIA.PREPARACAO?1-Math.max(0,i.tempo)/Math.max(.01,i.preparacaoTotal):0;
        double golpe=i.golpeVisual>0?Math.sin(i.golpeVisual/.30*Math.PI):0;
        g.setColor(new Color(0,0,0,65));g.fillOval(-22,-3,44,7);
        ramo(g,-6,-23,-12+passo, -3,7);ramo(g,7,-23,13-passo,-3,7);
        for(int lado=-1;lado<=1;lado+=2)for(int k=0;k<3;k++)ramo(g,lado*10,-5,lado*(16+k*3),0,2);
        g.translate(0,respirar+(i.recuo>0?2:0));
        Path2D tronco=new Path2D.Double();tronco.moveTo(-13,-51);tronco.curveTo(-21,-42,-10,-29,-10,-19);
        tronco.lineTo(11,-19);tronco.curveTo(12,-31,23,-45,12,-51);tronco.closePath();
        g.setPaint(new GradientPaint(-16,-46,new Color(135,119,71),18,-23,new Color(43,56,40)));
        g.fill(tronco);g.setColor(new Color(28,35,29));g.setStroke(new BasicStroke(2));g.draw(tronco);
        for(int k=0;k<8;k++){int x=-11+k*3;g.setColor(new Color(57,61,36));g.draw(new QuadCurve2D.Double(x,-48,x-7,-36,x+2,-23));}
        ramo(g,-12,-47,-23,-28+passo*.4,6);
        double maoX=23+carga*5+golpe*15, maoY=-29-carga*27+golpe*6;
        ramo(g,12,-46,maoX,maoY,pesado?11:5);
        for(int k=0;k<3;k++)ramo(g,maoX-2+k*3,maoY,maoX+5+k*3,maoY+9-k,2);
        for(int k=0;k<12;k++)folha(g,(int)(Math.sin(k*2.4)*16),-47+(k%4)*7,k);
        ramo(g,0,-49,0,-61,9);
        g.setPaint(new GradientPaint(-9,-70,new Color(127,122,73),11,-53,new Color(44,57,39)));
        g.fill(new Ellipse2D.Double(-10,-71,21,20));
        for(int k=0;k<4;k++)ramo(g,-8+k*5,-67,-13+k*8,-79-(k%2)*4,2);
        Color luz=flor?new Color(219,128,234):pesado?new Color(255,195,86):new Color(150,244,130);
        g.setColor(new Color(luz.getRed(),luz.getGreen(),luz.getBlue(),35));g.fillOval(-17,-75,35,28);
        g.setColor(luz);g.fillOval(-6,-65,5,3);g.fillOval(3,-65,5,3);
        if(flor)for(int k=0;k<7;k++){
            double a=k*Math.PI*2/7;g.setColor(k%2==0?new Color(96,52,107):new Color(149,80,144));
            g.fill(new Ellipse2D.Double(Math.cos(a)*(9+carga*6)-5,-65+Math.sin(a)*(9+carga*6)-8,10,16));
        }
        if(i.tipo.equals("arqueiro")){
            g.setColor(new Color(153,162,82));g.setStroke(new BasicStroke(3));g.draw(new Arc2D.Double(maoX-3,maoY-23,23,43,-85,170,Arc2D.OPEN));
            g.setStroke(new BasicStroke(1));g.draw(new Line2D.Double(maoX+10,maoY-23,maoX+10,maoY+20));
        }
        if(i.tipo.equals("xama")){ramo(g,maoX+5,-3,maoX+8,-81,4);g.setColor(luz);g.drawOval((int)maoX-1,-91,19,19);}
        if(pesado){g.setColor(new Color(91,101,60));g.fillPolygon(new int[]{12,25,29,19,9},new int[]{-50,-47,-30,-18,-27},5);}
        if(carga>0&&i.distancia()){
            g.setColor(new Color(172,245,135,(int)(carga*210)));g.fill(new Ellipse2D.Double(maoX-5-carga*5,maoY-5-carga*5,10+carga*10,10+carga*10));
        }
        g.dispose();
    }
    private static void ramo(Graphics2D g,double x,double y,double xx,double yy,float largura){
        g.setStroke(new BasicStroke(largura+2,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(new Color(30,39,29));g.draw(new Line2D.Double(x,y,xx,yy));
        g.setStroke(new BasicStroke(largura,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(new Color(111,102,63));g.draw(new Line2D.Double(x-1,y,xx-1,yy));
        g.setStroke(new BasicStroke(1));g.setColor(new Color(163,144,88));g.draw(new Line2D.Double(x-2,y,xx-2,yy));
    }
    private static void folha(Graphics2D g,int x,int y,int k){g.setColor(k%2==0?new Color(63,103,57):new Color(104,133,65));g.fillOval(x,y,8,4);g.setColor(new Color(145,160,85));g.drawLine(x+1,y+2,x+6,y+1);}
}
