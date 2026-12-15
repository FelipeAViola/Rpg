package view.util;

import controller.*;
import model.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

/** HUD em coordenadas logicas 1280x720; temas preservam a organizacao da informacao. */
public final class HudAventura {
    public record Tema(Color metal, Color brilho, Color recurso) {
        public static Tema para(String regiao) {
            return regiao.equals("caverna")
                    ? new Tema(new Color(109,146,161),new Color(168,222,231),new Color(104,161,224))
                    : new Tema(new Color(150,125,80),new Color(220,204,149),new Color(113,186,170));
        }
    }
    private String ultimaMensagem="";
    private double mensagemDesde;

    public void desenhar(Graphics2D g,MundoAcao mundo,GerenciadorJogo jogo,double tempo) {
        Tema tema=Tema.para(mundo.getMapa().tema());
        Personagem heroi=mundo.getHeroi();
        g.setColor(new Color(9,18,26,185));g.fillRoundRect(22,20,375,94,16,16);
        ornamento(g,22,20,375,94,tema);
        g.setColor(new Color(23,40,47));g.fillOval(32,30,68,68);
        AtlasPersonagem.obter(mundo.isMago()).retrato(g,33,30,66);
        g.setColor(tema.metal());g.setStroke(new BasicStroke(2));g.drawOval(31,29,70,70);
        String nome=heroi.getNome();
        g.setFont(new Font("SansSerif",Font.BOLD,15));
        while(g.getFontMetrics().stringWidth(nome)>250&&nome.length()>4)nome=nome.substring(0,nome.length()-4)+"...";
        texto(g,nome,115,39,15,tema.brilho());
        texto(g,(mundo.isMago()?"MAGO":"GUERREIRO")+"  /  NV "+jogo.getNivel(),115,55,10,new Color(175,194,196));
        barra(g,115,63,205,11,heroi.getVida()/(double)heroi.getVidaTotal(),new Color(183,63,78),tema);
        texto(g,heroi.getVida()+"/"+heroi.getVidaTotal(),327,73,10,Color.WHITE);
        int recurso=mundo.isMago()?((Mago)heroi).getMana():((Guerreiro)heroi).getFuria();
        int max=mundo.isMago()?((Mago)heroi).getManaTotal():100;
        barra(g,115,81,205,7,recurso/(double)max,mundo.isMago()?new Color(86,145,214):new Color(203,147,70),tema);
        texto(g,(mundo.isMago()?"MP ":"F ")+recurso,327,89,10,Color.WHITE);
        barra(g,115,94,205,3,mundo.getEnergia()/100,new Color(119,180,150),tema);
        texto(g,"XP "+jogo.getXp()+"   |   "+mundo.getMoedas()+" moedas",115,108,10,new Color(186,196,181));
        minimapa(g,mundo,tema);
        for(MundoAcao.Inimigo i:mundo.getInimigos())if(i.chefe()&&i.vivo()){
            texto(g,"GROM, GUARDIAO DAS RAIZES",452,40,15,tema.brilho());
            texto(g,i.fase()==3?"III  CORACAO EXPOSTO":i.fase()==2?"II  CORRUPCAO CRESCENTE":"I  DESPERTAR",518,58,10,Color.WHITE);
            barra(g,430,68,400,12,i.personagem.getVida()/(double)i.personagem.getVidaTotal(),new Color(182,80,83),tema);
            ornamento(g,422,61,416,26,tema);
            if(i.grom!=null){
                texto(g,i.grom.vulneravel()?"NUCLEO EXPOSTO — CONTRA-ATAQUE":i.grom.estado()==CombateGrom.Estado.DESPERTANDO?"ENTER para pular o despertar":i.grom.estado().toString().replace('_',' '),500,105,11,i.grom.vulneravel()?new Color(136,255,215):tema.brilho());
            }
        }
        if(mundo.isLaboratorioGrom())texto(g,"LAB GROM / sem save  F3 caixas  F4 fase  F5 reiniciar  F6 ataque  F8 pular",260,630,12,Color.CYAN);
        for(var i:mundo.getInimigos())if(i.grom!=null&&i.grom.estado()==CombateGrom.Estado.MORRENDO)texto(g,"O guardiao cede...  ENTER para pular",460,110,14,tema.brilho());
        if(!ultimaMensagem.equals(mundo.getMensagem())){ultimaMensagem=mundo.getMensagem();mensagemDesde=tempo;}
        if(tempo-mensagemDesde<7){
            g.setColor(new Color(8,20,28,165));g.fillRoundRect(24,130,690,28,6,6);
            texto(g,ultimaMensagem.length()>96?ultimaMensagem.substring(0,93)+"...":ultimaMensagem,36,149,12,new Color(220,228,211));
        }
        habilidades(g,mundo,tema,recurso);
        texto(g,"ESC opcoes  |  F11 tela cheia",24,702,11,new Color(176,193,194));
        texto(g,"M mapa   O missoes   I inventario",1030,702,10,new Color(176,193,194));
    }

    private static void retratoMago(Graphics2D g){ArteEcos.pessoa(g,0,0,1,0,false,true,false,-1,new Color(78,106,154),false);}

    private static void minimapa(Graphics2D g,MundoAcao m,Tema tema){
        int x=1032,y=23,w=224,h=70;
        g.setColor(new Color(8,19,29,190));g.fillRoundRect(x,y,w,h,8,8);ornamento(g,x,y,w,h,tema);
        double sx=(w-18)/(double)m.getMapa().largura();
        for(CorpoPlataforma.Bloco b:m.getMapa().blocos()){
            g.setColor(new Color(115,146,128));g.fillRect(x+9+(int)(b.x()*sx),y+9+(int)(b.y()*.09),Math.max(2,(int)(b.largura()*sx)),3);
        }
        for(RegiaoEldoria.Ponto p:m.getMapa().pontos()){
            if(p.tipo().equals("selo")&&!m.getFatos().contains("grom"))continue;
            if(m.getFatos().contains(p.id())&&!p.tipo().equals("saida"))continue;
            if(p.id().equals("irmao")&&m.getFatos().contains("tomas"))continue;
            g.setColor(p.tipo().equals("saida")?new Color(153,203,217):tema.brilho());
            g.fillRect(x+8+(int)(p.x()*sx),y+3+(int)(p.y()*.09),3,3);
        }
        for(MundoAcao.Inimigo i:m.getInimigos())if(i.vivo()){
            g.setColor(new Color(218,118,116));g.fillRect(x+9+(int)(i.corpo.centroX()*sx),y+6+(int)(i.corpo.base()*.09),3,3);
        }
        int px=x+9+(int)(m.getCorpo().centroX()*sx),py=y+3+(int)(m.getCorpo().base()*.09);
        g.setColor(new Color(205,249,235));g.fillPolygon(new int[]{px,px+4,px,px-4},new int[]{py-5,py,py+5,py},4);
        texto(g,m.getMapa().nome(),x,111,13,tema.brilho());
        String objetivo=m.naCasaLia()?"Vila de Eldoria":!m.getFatos().contains("grom")?"Encontre o primeiro guardiao":"Recolha o primeiro selo";
        texto(g,objetivo,x,127,10,new Color(190,206,198));
    }

    private static void habilidades(Graphics2D g,MundoAcao m,Tema tema,int recurso){
        String[] teclas={"J","K","L","SHIFT","H",m.isMago()?"U":"I",m.isMago()?"R":"O"};
        long pocoes=m.getBolsa().listarItens().stream().filter(i->i instanceof Pocao).count();
        for(int i=0;i<7;i++){
            int x=423+i*63,y=650;boolean pronto=i!=1||recurso>=(m.isMago()?30:100);
            g.setColor(new Color(9,22,31,215));g.fillRoundRect(x,y,53,47,8,8);
            g.setColor(pronto?tema.metal():new Color(74,81,83));g.drawRoundRect(x,y,53,47,8,8);
            icone(g,x+26,y+20,i,pronto?tema.brilho():new Color(103,115,117));
            if(i==3&&m.getRecargaEsquiva()>0){g.setColor(new Color(7,17,26,180));g.fillRect(x+2,y+2,49,(int)(43*m.getRecargaEsquiva()/.85));}
            texto(g,teclas[i],x+8,y+43,9,new Color(201,218,211));
            if(i==4)texto(g,""+pocoes,x+37,y+16,10,Color.WHITE);
        }
    }
    private static void icone(Graphics2D g,int x,int y,int i,Color cor){
        g.setColor(cor);g.setStroke(new BasicStroke(2));
        switch(i){
            case 0->{g.drawLine(x-8,y+9,x+9,y-10);g.drawLine(x-8,y-1,x+1,y+8);}
            case 1->{g.drawOval(x-10,y-10,20,20);g.drawPolygon(new int[]{x,x+5,x,x-5},new int[]{y-13,y,y+13,y},4);}
            case 2->g.drawPolygon(new int[]{x-10,x+10,x+8,x,x-8},new int[]{y-10,y-10,y+4,y+12,y+4},5);
            case 3->{g.drawArc(x-10,y-8,21,17,40,250);g.drawLine(x+10,y-5,x+4,y-7);}
            case 4->{g.drawRoundRect(x-6,y-6,12,17,4,4);g.drawRect(x-4,y-12,8,5);g.drawLine(x-4,y+3,x+4,y+3);}
            default->{g.drawOval(x-9,y-9,18,18);g.drawLine(x-12,y,x+12,y);g.drawLine(x,y-12,x,y+12);}
        }
    }
    public static void ornamento(Graphics2D g,int x,int y,int w,int h,Tema tema){
        g.setColor(tema.metal());g.setStroke(new BasicStroke(1));g.drawRoundRect(x,y,w,h,10,10);
        for(int sinal:new int[]{-1,1}){
            int px=sinal<0?x:x+w;
            g.draw(new QuadCurve2D.Double(px,y+20,px+sinal*15,y-8,px-sinal*24,y));
            g.fillOval(px-sinal*14-3,y-3,6,4);
        }
    }
    private static void barra(Graphics2D g,int x,int y,int w,int h,double valor,Color cor,Tema tema){
        g.setColor(new Color(8,16,24));g.fillRoundRect(x-1,y-1,w+2,h+2,4,4);
        g.setPaint(new GradientPaint(0,y,cor.brighter(),0,y+h,cor.darker()));
        g.fillRoundRect(x,y,(int)(w*Math.max(0,Math.min(1,valor))),h,3,3);
        g.setColor(new Color(255,244,210,75));g.drawLine(x,y,x+(int)(w*Math.max(0,Math.min(1,valor))),y);
    }
    private static void texto(Graphics2D g,String s,int x,int y,int tamanho,Color cor){
        g.setFont(new Font("SansSerif",Font.BOLD,Math.max(11,tamanho)));g.setColor(new Color(3,9,14,150));g.drawString(s,x+1,y+1);g.setColor(cor);g.drawString(s,x,y);
    }
}
