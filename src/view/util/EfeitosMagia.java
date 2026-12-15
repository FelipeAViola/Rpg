package view.util;

import controller.MundoAcao;
import java.awt.*;
import java.awt.geom.Path2D;

/** Efeitos limitados e deterministas: nao criam particulas, dano ou colisoes. */
public final class EfeitosMagia {
    private EfeitosMagia() { }

    public static Color cor(String elemento) {
        return switch (elemento) {
            case "fogo" -> new Color(255, 153, 65);
            case "gelo" -> new Color(162, 235, 255);
            default -> new Color(143, 175, 255);
        };
    }

    public static void personagem(Graphics2D original, MundoAcao m, double tempo) {
        Graphics2D g = (Graphics2D)original.create();
        double x = m.getCorpo().centroX(), y = m.getCorpo().y + 21;
        if (m.getAtaqueTempo() >= 0 && m.getAtaqueTempo() < .30) {
            g.translate(x + m.getDirecao() * 24, y);
            Color cor = cor(m.getElementoAtaque());
            double carga = Math.min(1, m.getAtaqueTempo() / .14);
            for (int k = 3; k >= 1; k--) {
                int r = (int)((5 + carga * 5) * k);
                g.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), 28));
                g.fillOval(-r, -r, r * 2, r * 2);
            }
            g.rotate(tempo * 3);
            g.setColor(cor);g.setStroke(new BasicStroke(1.3f));
            g.drawRect(-9,-9,18,18);g.rotate(Math.PI/4);g.drawRect(-9,-9,18,18);
            g.dispose();g = (Graphics2D)original.create();
        }
        // A mesma condicao utilizada por ferir(): defesa requer energia para absorver um golpe.
        if (m.isDefesaAtiva() && m.getHeroi().personagemVivo()) {
            g.translate(x,y+4);
            g.setColor(new Color(126,174,255,25));g.fillOval(-35,-39,70,78);
            g.setColor(new Color(164,207,255,180));g.setStroke(new BasicStroke(2));
            g.drawOval(-35,-39,70,78);g.drawArc(-30,-34,60,68,(int)(tempo*65),110);
            for (int k=0;k<6;k++) {
                double a=tempo*.6+k*Math.PI/3;
                int px=(int)(Math.cos(a)*35),py=(int)(Math.sin(a)*39);
                g.drawLine(px-3,py-3,px+3,py+3);g.drawLine(px-3,py+3,px+3,py-3);
            }
        } else if (m.getMeditacaoVisual() > 0) {
            g.translate(x,m.getCorpo().base()-3);g.scale(1,.3);
            g.setColor(new Color(165,190,255,150));g.drawOval(-35,-35,70,70);
            for (int k=0;k<8;k++) { g.rotate(Math.PI/4);g.drawLine(28,-3,35,3); }
        }
        g.dispose();
    }

    public static void projetil(Graphics2D original, MundoAcao.Projetil p, double tempo) {
        Graphics2D g=(Graphics2D)original.create();
        g.translate(p.x,p.y);
        if(p.deGrom&&p.elemento.equals("onda-grom"))g.scale(p.vx<0?-1:1,1);
        else g.rotate(Math.atan2(p.vy,p.vx));
        if(p.deGrom){
            if(p.elemento.equals("onda-grom")){
                AtlasGromEfeitos.desenhar(g,7,0,12,44,28);
            }else if(p.elemento.equals("veneno-grom")){
                g.setColor(new Color(164,103,190,50));g.fillOval(-15,-12,30,24);AtlasGromEfeitos.esporo(g);
            }else{
                for(int n=0;n<5;n++){g.setColor(new Color(110,209,152,90-n*15));g.drawLine(-n*7,-2,-n*7-12,1);}
                AtlasGromEfeitos.desenhar(g,3,0,7,40,14);
            }
            g.dispose();return;
        }
        Color cor=p.hostil?new Color(226,109,136):cor(p.elemento);
        for(int k=7;k>=1;k--) {
            int raio=Math.max(2,10-k);
            g.setColor(new Color(cor.getRed(),cor.getGreen(),cor.getBlue(),100-k*11));
            int osc=(int)(Math.sin(tempo*22+k)*3);
            g.fillOval(-k*6-raio,osc-raio,raio*2,raio*2);
        }
        g.setColor(new Color(cor.getRed(),cor.getGreen(),cor.getBlue(),40));g.fillOval(-17,-17,34,34);
        g.setColor(cor);
        if(p.elemento.equals("espinho")) {
            g.setColor(new Color(156,202,99));g.fillPolygon(new int[]{17,-9,-5,-9},new int[]{0,-5,0,5},4);
            g.setColor(new Color(230,246,177));g.drawLine(-5,0,14,0);
        } else if(p.elemento.equals("gelo")) {
            Path2D cristal=new Path2D.Double();cristal.moveTo(16,0);cristal.lineTo(-7,-7);
            cristal.lineTo(-13,0);cristal.lineTo(-7,7);cristal.closePath();g.fill(cristal);
            g.setColor(Color.WHITE);g.drawLine(-9,0,13,0);
        } else if(p.elemento.equals("fogo")) {
            for(int k=0;k<3;k++) {g.setColor(k==0?cor:k==1?new Color(255,205,83):new Color(255,247,207));
                int r=10-k*3;g.fillOval(-r,-r,r*2,r*2);}
            g.setColor(new Color(255,217,123));
            for(int k=0;k<4;k++)g.fillRect(-12-k*5,(int)(Math.sin(tempo*19+k*2)*10),2,2);
        } else {
            g.fillOval(-9,-7,18,p.elemento.equals("onda")?24:14);
            g.setColor(new Color(246,250,255));g.fillOval(-4,-3,8,6);
            g.drawArc(-13,-11,26,22,(int)(tempo*520),140);
        }
        g.dispose();
    }
}
