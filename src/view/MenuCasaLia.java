package view;

import controller.MundoAcao;
import model.Alimento;
import view.util.AssetManager;

import java.awt.*;
import java.awt.geom.Path2D;
import java.util.stream.Collectors;

final class MenuCasaLia {
    private static final Color OURO=new Color(234,197,138), PAPEL=new Color(239,221,186);
    private static final Alimento.Receita[] RECEITAS=Alimento.Receita.values();
    private static final int LINHA=198, PASSO=66, BOTOES=412;
    private int receita, opcao;
    private String aviso="";

    void abrir() { receita=opcao=0;aviso=""; }

    static boolean aberto(MundoAcao mundo) {
        return switch(mundo.getDialogo()) {
            case "camaLia","cozinhaLia","notasLia" -> true;
            default -> false;
        };
    }

    void tecla(MundoAcao mundo,String tecla) {
        if (tecla.equals("ESCAPE")) { mundo.fecharInteracaoResidencia();return; }
        boolean cozinha=mundo.getDialogo().equals("cozinhaLia");
        switch (tecla) {
            case "UP","DOWN" -> {
                int delta=tecla.equals("UP")?-1:1;
                if (cozinha) receita=Math.floorMod(receita+delta,RECEITAS.length);
                aviso="";
            }
            case "LEFT","RIGHT" -> {
                int total=cozinha?3:mundo.opcoesDialogo().size();
                opcao=Math.floorMod(opcao+(tecla.equals("LEFT")?-1:1),total);
                aviso="";
            }
            case "ENTER","E" -> confirmar(mundo,cozinha);
            default -> { }
        }
    }

    void mouse(MundoAcao mundo,int x,int y) {
        if (x<218 || x>=742) return;
        boolean cozinha=mundo.getDialogo().equals("cozinhaLia");
        if (cozinha && y>=LINHA && y<LINHA+PASSO*RECEITAS.length) {
            receita=(y-LINHA)/PASSO;
            aviso="";
        } else if (y>=BOTOES && y<BOTOES+40) {
            int total=cozinha?3:mundo.opcoesDialogo().size();
            opcao=(x-218)*total/524;
            confirmar(mundo,cozinha);
        }
    }

    private void confirmar(MundoAcao mundo,boolean cozinha) {
        if (!cozinha) mundo.escolher(opcao+1);
        else if (opcao==2) mundo.fecharInteracaoResidencia();
        else {
            mundo.prepararRefeicao(RECEITAS[receita],opcao==1);
            if (aberto(mundo)) aviso=mundo.getMensagem();
        }
    }

    void desenhar(Graphics2D g,MundoAcao mundo,boolean controle) {
        g.setColor(new Color(8,10,16,150));g.fillRect(-60,0,1080,600);
        AssetManager.caixaDialogo(g,187,121,586,385);
        g.setPaint(new GradientPaint(215,150,new Color(52,37,28),715,480,new Color(24,23,24)));
        g.fillRect(211,145,538,337);
        boolean cozinha=mundo.getDialogo().equals("cozinhaLia");
        String titulo=cozinha?"Cozinha de Lia":mundo.getDialogo().equals("camaLia")?"Descansar":"Caderno de Lia";
        texto(g,titulo,220,180,25,OURO,true);
        g.setColor(new Color(133,98,63));g.drawLine(218,188,742,188);
        if (cozinha) {
            for (int i=0;i<RECEITAS.length;i++) receita(g,mundo,i);
            if (!aviso.isEmpty()) texto(g,aviso,220,402,13,OURO,false);
            botoes(g,"Preparar e guardar","Preparar e consumir","Voltar");
        } else if (mundo.getDialogo().equals("camaLia")) {
            texto(g,"Recupere toda a vida e a energia.",220,245,17,PAPEL,false);
            if (mundo.isMago()) texto(g,"O descanso também restaura toda a mana.",220,275,17,PAPEL,false);
            texto(g,"A cama será seu novo ponto de retorno.",220,325,17,PAPEL,false);
            botoes(g,"Descansar e salvar","Voltar");
        } else {
            texto(g,"Tomás levou a lanterna menor. Deixei-lhe a maior na janela.",220,245,17,PAPEL,false);
            texto(g,"Da trilha da caverna, a luz de casa parece uma estrela.",220,280,17,PAPEL,false);
            botoes(g,"Fechar o caderno");
        }
        texto(g,controle?"Direcional  ·  A confirmar  ·  B voltar":"Setas  ·  Enter confirmar  ·  Esc voltar",
                220,474,12,PAPEL,false);
    }

    private void receita(Graphics2D g,MundoAcao mundo,int i) {
        int y=LINHA+i*PASSO;
        Alimento.Receita item=RECEITAS[i];
        g.setColor(i==receita?new Color(91,63,39):new Color(39,32,28));
        g.fillRoundRect(218,y,524,58,6,6);
        g.setColor(i==receita?OURO:new Color(99,74,53));
        g.drawRoundRect(218,y,524,58,6,6);
        icone(g,i,251,y+35);
        texto(g,item.nome(),281,y+22,17,PAPEL,true);
        texto(g,item.beneficio(),568,y+22,13,OURO,false);
        String ingredientes=item.ingredientes().stream().distinct()
                .map(tipo->tipo.nome()+" "+mundo.getBolsa().quantidade(tipo)+"/"
                        +java.util.Collections.frequency(item.ingredientes(),tipo))
                .collect(Collectors.joining("   ·   "));
        texto(g,ingredientes,281,y+45,13,mundo.getBolsa().temIngredientes(item)?PAPEL:new Color(237,158,136),false);
    }

    private void botoes(Graphics2D g,String... rotulos) {
        for (int i=0;i<rotulos.length;i++) {
            int x=218+524*i/rotulos.length,w=524*(i+1)/rotulos.length+218-x-4;
            g.setColor(i==opcao?new Color(111,74,42):new Color(46,36,31));g.fillRoundRect(x,BOTOES,w,40,6,6);
            g.setColor(i==opcao?OURO:new Color(119,88,60));g.drawRoundRect(x,BOTOES,w,40,6,6);
            texto(g,rotulos[i],x+12,BOTOES+25,13,PAPEL,false);
        }
    }

    private static void icone(Graphics2D original,int indice,int x,int y) {
        Graphics2D g=(Graphics2D)original.create();
        g.translate(x,y);g.setStroke(new BasicStroke(2));
        g.setColor(new Color(19,17,18,160));g.fillOval(-18,5,36,7);
        if (indice==2) {
            g.setPaint(new GradientPaint(-12,-7,new Color(110,164,180),9,9,new Color(35,57,92)));
            g.fillRoundRect(-11,-17,20,25,6,6);
            g.setColor(new Color(213,177,119));g.drawRoundRect(-11,-17,20,25,6,6);
            g.drawArc(5,-14,13,15,-95,195);g.drawLine(-7,1,5,1);
        } else {
            g.setPaint(new GradientPaint(0,-11,new Color(178,129,83),2,8,new Color(73,39,34)));
            g.fillArc(-16,-20,32,29,180,180);
            g.setColor(indice==0?new Color(153,154,75):new Color(201,118,56));g.fillOval(-16,-11,32,8);
            g.setColor(new Color(233,194,128));g.drawOval(-16,-11,32,8);
            g.setColor(new Color(225,209,167,170));
            Path2D vapor=new Path2D.Double();
            vapor.moveTo(-3,-13);vapor.curveTo(6,-17,-9,-23,1,-28);g.draw(vapor);
        }
        g.dispose();
    }

    private static void texto(Graphics2D g,String s,int x,int y,int tamanho,Color cor,boolean titulo) {
        g.setFont(new Font(titulo?"Serif":"SansSerif",titulo?Font.BOLD:Font.PLAIN,tamanho));
        g.setColor(cor);g.drawString(s,x,y);
    }
}
