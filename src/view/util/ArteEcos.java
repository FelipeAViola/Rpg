package view.util;

import model.*;
import controller.MundoAcao;
import java.awt.*;

/** Arte procedural original: cenario em camadas e personagens articulados. */
public final class ArteEcos {
    private ArteEcos(){ }
    public static void fundo(Graphics2D g,RegiaoEldoria.Mapa mapa,double camera,double tempo) {
        boolean caverna=mapa.tema().equals("caverna"),vila=mapa.tema().equals("vila");
        g.setPaint(new GradientPaint(0,0,caverna?new Color(11,15,29):new Color(18,30,48),0,600,caverna?new Color(33,42,56):new Color(73,103,107)));
        g.fillRect(0,0,960,600);
        if(!caverna){
            g.setColor(new Color(226,221,179));g.fillOval(724-(int)(camera*.025),104,66,66);
            g.setColor(new Color(195,208,192,16));g.fillOval(692-(int)(camera*.025),72,130,130);
        }
        for(int camada=0;camada<3;camada++){
            double fator=.12+camada*.18;
            for(int i=-2;i<18;i++){
                int px=i*135-(int)(camera*fator)%135;
                int altura=130+(i*37+540)%140,py=500-altura;
                g.setColor(camada==0?new Color(27,47,62):camada==1?new Color(26,57,61):new Color(27,65,60));
                if(caverna){g.setColor(new Color(20+camada*4,25+camada*5,40+camada*6));g.fillPolygon(new int[]{px-60,px+45,px+120},new int[]{500,py-60,500},3);}
                else {g.fillRect(px+40,py,15,altura);for(int k=0;k<4;k++)g.fillPolygon(new int[]{px-20+k*8,px+48,px+115-k*8},new int[]{py+115-k*34,py-80-k*8,py+115-k*34},3);}
            }
        }
        g.setColor(new Color(150,194,185,13));g.fillOval(-150-(int)(camera*.04)%200,315,1400,95);
        for(int i=0;i<22;i++){
            int px=(int)((i*109+Math.sin(tempo*.4+i)*40-camera*.25+10000)%1000);
            int py=100+(int)((i*43+tempo*9)%365);
            g.setColor(new Color(175,219,186,40+i%3*25));g.fillRect(px,py,2,2);
        }
        if(vila)for(int i=0;i<5;i++)casa(g,180+i*430-(int)camera,350,i%2==0);
    }
    public static void terreno(Graphics2D g,RegiaoEldoria.Mapa mapa) {
        boolean caverna=mapa.tema().equals("caverna");
        for(CorpoPlataforma.Bloco b:mapa.blocos()){
            int x=(int)b.x(),y=(int)b.y(),w=(int)b.largura(),h=(int)b.altura();
            g.setColor(b.atravessavel()?new Color(73,67,58):new Color(34,38,43));g.fillRect(x,y,w,h);
            g.setColor(caverna?new Color(93,113,130):new Color(86,126,84));g.fillRect(x,y,w,7);
            g.setColor(caverna?new Color(125,153,163):new Color(138,166,101));g.fillRect(x,y,w,2);
            g.setColor(new Color(0,0,0,40));g.fillRect(x,y+8,w,5);
            for(int px=x+12;px<x+w;px+=31){g.setColor(new Color(70,74,75));g.fillRect(px,y+22+(px%17),9,4);}
            if(b.atravessavel()){g.setColor(new Color(47,47,48));g.fillRect(x+15,y+15,6,23);g.fillRect(x+w-22,y+15,6,23);}
        }
        if(caverna)for(int i=0;i<17;i++){
            int px=70+i*159,py=496;g.setColor(new Color(105,150,185));g.fillPolygon(new int[]{px,px+9,px+18},new int[]{py,py-28-i%3*9,py},3);
            g.setColor(new Color(176,221,230));g.drawLine(px+9,py-25,px+10,py-3);
        }
        if(mapa.tema().equals("ruinas")||mapa.tema().equals("arena"))for(int i=0;i<7;i++){
            int px=160+i*350;g.setColor(new Color(62,76,80));g.fillRect(px,370,26,130);g.fillRect(px-7,363,40,12);
            g.setColor(new Color(102,123,114));g.fillRect(px+4,379,4,110);
        }
    }
    private static void casa(Graphics2D g,int x,int y,boolean luz){
        g.setColor(new Color(74,66,62));g.fillRect(x,y,195,150);
        g.setColor(new Color(41,45,54));g.fillPolygon(new int[]{x-22,x+95,x+217},new int[]{y+4,y-83,y+4},3);
        g.setColor(new Color(82,94,99));g.drawLine(x-22,y+3,x+95,y-83);g.drawLine(x+95,y-83,x+217,y+3);
        g.setColor(new Color(127,105,78));for(int k=0;k<5;k++)g.fillRect(x+8+k*42,y+4,6,146);
        g.setColor(new Color(26,31,37));g.fillRoundRect(x+74,y+55,48,95,22,22);
        g.setColor(luz?new Color(238,188,98):new Color(75,105,121));g.fillRect(x+23,y+35,29,39);g.fillRect(x+143,y+35,29,39);
        g.setColor(new Color(66,54,45));g.fillRect(x+35,y+35,4,39);g.fillRect(x+155,y+35,4,39);
    }
    public static void pessoa(Graphics2D original,double x,double base,int direcao,double tempo,boolean andar,boolean mago,boolean escudo,double ataque,Color roupa,boolean morto) {
        Graphics2D g=(Graphics2D)original.create();g.translate(x,base);g.scale(direcao,1);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        if(morto){g.rotate(-1.4);g.scale(1,.75);}
        double passo=andar?Math.sin(tempo*13)*7:Math.sin(tempo*2)*.6;
        g.setColor(new Color(0,0,0,80));g.fillOval(-22,-4,44,8);
        g.setStroke(new BasicStroke(8,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(new Color(37,42,49));g.drawLine(-7,-25,-9+(int)passo,-5);g.drawLine(7,-25,9-(int)passo,-5);
        g.setStroke(new BasicStroke(6));g.setColor(new Color(104,78,56));g.drawLine(-12+(int)passo,-3,-3+(int)passo,-3);g.drawLine(5-(int)passo,-3,16-(int)passo,-3);
        java.awt.geom.Path2D capa=new java.awt.geom.Path2D.Double();
        capa.moveTo(-12,-56);capa.curveTo(-24,-39,-16+passo,-19,-23+passo,-9);capa.quadTo(-1,-14,12,-8);capa.lineTo(13,-48);capa.closePath();
        g.setPaint(new GradientPaint(-20,-40,roupa.darker().darker(),12,-30,roupa));g.fill(capa);
        java.awt.geom.Path2D casaco=new java.awt.geom.Path2D.Double();
        casaco.moveTo(-9,-53);casaco.quadTo(1,-59,12,-51);casaco.quadTo(10,-34,15,-21);casaco.lineTo(-14,-21);casaco.quadTo(-7,-36,-9,-53);casaco.closePath();
        g.setPaint(new GradientPaint(-9,-40,roupa.brighter(),14,-28,roupa.darker()));g.fill(casaco);
        g.setColor(new Color(222,194,126,120));g.setStroke(new BasicStroke(1));g.drawLine(-5,-49,-9,-25);g.drawLine(5,-50,9,-25);
        g.setColor(new Color(86,65,47));g.fillRoundRect(-13,-27,28,5,2,2);g.setColor(new Color(219,186,109));g.drawRect(-1,-28,5,6);
        g.setColor(new Color(202,164,127));g.fillRoundRect(-5,-72,17,22,8,8);g.fillOval(9,-65,6,7);
        g.setColor(new Color(50,43,42));g.fillArc(-8,-74,22,19,0,195);g.fillRoundRect(-8,-67,6,14,3,3);
        g.setColor(new Color(19,30,38));g.fillOval(7,-64,2,3);
        if(mago){g.setPaint(new GradientPaint(0,-88,roupa.brighter(),0,-66,roupa.darker()));g.fillPolygon(new int[]{-16,-4,14},new int[]{-67,-91,-67},3);g.setColor(new Color(168,168,180));g.drawArc(-20,-71,41,9,180,180);}
        else {g.setColor(new Color(171,184,179));g.fillArc(-12,-55,16,14,0,180);g.drawLine(-7,-49,-8,-38);}
        double golpe=ataque>=0?Math.sin(Math.min(1,ataque/.4)*Math.PI):0;
        int maoX=(int)(15+golpe*11),maoY=(int)(-40-golpe*10);
        g.setStroke(new BasicStroke(7,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(roupa.darker());g.drawLine(8,-49,maoX,maoY);
        g.setColor(new Color(205,169,132));g.fillOval(maoX-3,maoY-3,7,7);
        if(escudo){g.setPaint(new GradientPaint(7,-45,new Color(144,179,190),31,-15,new Color(46,81,103)));g.fillOval(6,-48,29,37);g.setColor(new Color(224,197,129));g.setStroke(new BasicStroke(2));g.drawOval(7,-47,27,35);g.drawLine(20,-43,20,-16);g.drawLine(10,-32,30,-32);}
        else if(!mago&&ataque!=-2){Graphics2D arma=(Graphics2D)g.create();arma.translate(maoX,maoY);arma.rotate(ataque>=0?-1.8+Math.min(1,ataque/.32)*3.1:.5);arma.setColor(new Color(112,81,52));arma.fillRoundRect(0,-3,14,6,2,2);arma.setColor(new Color(223,189,115));arma.fillRect(12,-8,4,16);arma.setColor(new Color(215,234,239));arma.fillPolygon(new int[]{16,49,56,49,16},new int[]{-4,-2,0,3,4},5);arma.dispose();}
        else if(mago){g.setColor(new Color(118,96,65));g.setStroke(new BasicStroke(3));g.drawLine(maoX+6,-65,maoX+1,-2);g.setColor(new Color(108,206,239,70));g.fillOval(maoX-6,-82,27,27);g.setColor(new Color(180,230,249));g.fillPolygon(new int[]{maoX+7,maoX+12,maoX+5,maoX},new int[]{-78,-70,-62,-70},4);}
        g.dispose();
    }
    public static void monstro(Graphics2D original,MundoAcao.Inimigo i,double tempo){
        if(i.tipo.equals("soldado")){ArteVegetal.desenhar(original,i);return;}
        if(i.chefe()){ArteGrom.desenhar(original,i);return;}
        if(i.clarão<=0){desenharMonstro(original,i,tempo);return;}
        java.awt.image.BufferedImage imagem=new java.awt.image.BufferedImage(280,250,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D quadro=imagem.createGraphics();
        quadro.translate(140-i.corpo.centroX(),244-i.corpo.base());desenharMonstro(quadro,i,tempo);quadro.dispose();
        float brilho=(float)(i.clarão/.12*85);
        java.awt.image.RescaleOp flash=new java.awt.image.RescaleOp(new float[]{1,1,1,1},new float[]{brilho,brilho,brilho,0},null);
        original.drawImage(imagem,flash,(int)i.corpo.centroX()-140,(int)i.corpo.base()-244);
    }
    private static void desenharMonstro(Graphics2D original,MundoAcao.Inimigo i,double tempo){
        if(i.vegetal()){ ArteVegetal.desenhar(original,i); return; }
        CorpoPlataforma c=i.corpo;
        Graphics2D g=(Graphics2D)original.create();g.translate(c.centroX(),c.base());
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        if(i.chefe()){
            g.scale(1.45,1.45);
            if(!i.vivo()){g.rotate(Math.min(1.2,i.morte)*.16);g.scale(1,Math.max(.04,1-i.morte));}
            double pulso=Math.sin(tempo*2)*2;
            g.setColor(new Color(0,0,0,100));g.fillOval(-61,-5,122,11);
            g.setStroke(new BasicStroke(13,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            for(int sinal:new int[]{-1,1}){
                int mao=(int)(sinal*(i.estado==MundoAcao.EstadoIA.PREPARACAO?65:57));
                int maoY=i.estado==MundoAcao.EstadoIA.PREPARACAO?-74:-29;
                g.setColor(new Color(66,64,43));g.draw(new java.awt.geom.QuadCurve2D.Double(sinal*26,-76,mao,-62,mao,maoY));
                g.draw(new java.awt.geom.QuadCurve2D.Double(sinal*19,-35,sinal*28,-7,sinal*52,-2));
                g.setStroke(new BasicStroke(4));g.setColor(new Color(123,121,72));g.draw(new java.awt.geom.QuadCurve2D.Double(sinal*18,-34,sinal*30,-10,sinal*52,-2));
                g.setStroke(new BasicStroke(13,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            }
            java.awt.geom.Path2D torso=new java.awt.geom.Path2D.Double();torso.moveTo(-37,-91);torso.curveTo(-49,-70,-28,-31,-24,-20);torso.quadTo(0,-34,28,-20);torso.curveTo(27,-47,46,-74,34,-94);torso.closePath();
            g.setPaint(new GradientPaint(-40,-70,new Color(56,66,44),37,-40,new Color(125,119,72)));g.fill(torso);
            Shape recorte=g.getClip();g.clip(torso);java.util.Random r=new java.util.Random(14);
            for(int k=0;k<90;k++){int x=r.nextInt(82)-41,y=r.nextInt(87)-100;g.setColor(new Color(30,42,30,100));g.setStroke(new BasicStroke(1));g.draw(new java.awt.geom.QuadCurve2D.Double(x,y,x-5,y+8,x+2,y+19));}
            g.setClip(recorte);
            g.setColor(new Color(68,96,53));for(int k=0;k<25;k++){double a=k*2.399;int x=(int)(Math.cos(a)*34),y=-92+(int)(Math.sin(a)*15);g.fillOval(x-10,y-6,20,12);}
            g.setColor(new Color(93,99,60));g.fillRoundRect(-22,-110+(int)pulso,44,32,18,18);
            g.setStroke(new BasicStroke(5,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            for(int sinal:new int[]{-1,1}){g.setColor(new Color(92,105,65));g.draw(new java.awt.geom.QuadCurve2D.Double(sinal*15,-103,sinal*25,-130,sinal*40,-139));g.drawLine(sinal*28,-126,sinal*53,-128);g.drawLine(sinal*24,-122,sinal*20,-146);}
            Color luz=i.personagem.getVida()<i.personagem.getVidaTotal()/2?new Color(253,166,89):new Color(170,237,180);
            g.setColor(new Color(luz.getRed(),luz.getGreen(),luz.getBlue(),35));g.fillOval(-29,-82,58,60);
            g.setColor(luz);g.fillOval(-17,-97+(int)pulso,10,4);g.fillOval(7,-97+(int)pulso,10,4);
            g.fillPolygon(new int[]{0,11,0,-11},new int[]{-72,-56,-38,-56},4);
            g.setColor(new Color(234,255,215));g.drawLine(0,-66,0,-45);
        }else if(i.tipo.equals("mago")||i.tipo.equals("miniboss")){
            if(i.tipo.equals("miniboss"))g.scale(1.16,1.12);
            pessoa(g,0,0,(int)i.direcao,tempo,Math.abs(c.vx)>5,i.tipo.equals("mago"),false,i.estado==MundoAcao.EstadoIA.PREPARACAO?.05:-1,i.tipo.equals("mago")?new Color(83,66,119):new Color(117,72,69),!i.vivo());
            if(i.tipo.equals("miniboss")){g.setColor(new Color(145,122,93));g.setStroke(new BasicStroke(3));g.drawArc(-18,-84,17,26,90,170);g.drawArc(5,-84,17,26,-80,170);}
        }else{
            g.scale(i.direcao*.9,.9);if(!i.vivo())g.rotate(-Math.min(1.5,i.morte*4));
            double passo=Math.abs(c.vx)>5?Math.sin(tempo*13)*6:0;
            if(i.tipo.equals("voador")){g.setColor(new Color(102,81,132,180));int asa=(int)(Math.sin(tempo*13)*15);g.fillPolygon(new int[]{-7,-47,-34,-17},new int[]{-35,-65+asa,-20,-28},4);g.fillPolygon(new int[]{7,47,34,17},new int[]{-35,-65+asa,-20,-28},4);}
            g.setColor(new Color(202,203,172));g.setStroke(new BasicStroke(4,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            g.drawLine(-6,-23,-10+(int)passo,-4);g.drawLine(6,-23,10-(int)passo,-4);g.drawLine(-6,-23,6,-23);
            g.drawLine(0,-46,0,-23);for(int k=0;k<4;k++)g.drawArc(-11,-45+k*5,22,9,180,180);
            g.setColor(i.tipo.equals("veloz")?new Color(116,151,106):new Color(213,213,179));g.fillOval(-10,-66,23,21);g.fillRoundRect(-5,-52,15,10,3,3);
            g.setColor(new Color(32,48,48));g.fillOval(-5,-60,6,7);g.fillOval(5,-60,6,7);g.fillPolygon(new int[]{2,0,4},new int[]{-53,-49,-49},3);
            g.setColor(new Color(74,81,70));for(int k=0;k<4;k++)g.drawLine(-3+k*3,-46,-3+k*3,-42);
            if(i.tipo.equals("veloz")){g.setColor(new Color(100,132,89));g.fillPolygon(new int[]{-9,-23,-10},new int[]{-60,-67,-52},3);g.fillPolygon(new int[]{11,23,12},new int[]{-60,-65,-52},3);}
            double antecipacao=i.estado==MundoAcao.EstadoIA.PREPARACAO?-14:0;
            g.setColor(new Color(190,194,164));g.setStroke(new BasicStroke(4,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.drawLine(9,-43,22,-32+(int)antecipacao);g.drawLine(-8,-43,-16,-30);
            if(i.tipo.equals("arqueiro")){g.setColor(new Color(144,113,72));g.setStroke(new BasicStroke(3));g.drawArc(15,-61,25,47,-85,170);g.setColor(new Color(201,206,177));g.setStroke(new BasicStroke(1));g.drawLine(29,-60,29,-15);g.drawLine(8,-36,46,-36);}
            else if(i.tipo.equals("escudo")){g.setPaint(new GradientPaint(15,-46,new Color(135,157,153),38,-12,new Color(40,62,67)));g.fillOval(12,-48,29,38);g.setColor(new Color(197,181,121));g.setStroke(new BasicStroke(2));g.drawOval(12,-48,29,38);g.drawLine(27,-44,27,-13);}
            else{g.setColor(new Color(167,192,199));g.setStroke(new BasicStroke(3));g.drawLine(22,-32+(int)antecipacao,46,-53+(int)antecipacao);g.setColor(new Color(156,129,75));g.drawLine(20,-40+(int)antecipacao,29,-31+(int)antecipacao);}
        }
        g.dispose();
    }
}
