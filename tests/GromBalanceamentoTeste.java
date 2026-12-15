import controller.*;
import model.*;
import java.util.*;

/** Bots de ensaio usam comandos reais, sem teleporte, cura extra ou dano artificial. Nao substituem humanos. */
public final class GromBalanceamentoTeste {
    public record Resultado(boolean mago,boolean venceu,double segundos,int recebidos,int vidaAntesPremio,int ataques,int especiais,int meditacoes,int pocoes,int fases,Map<String,Integer> danoPorAtaque) { }
    public static Resultado rodar(boolean mago,boolean reagir)throws Exception{
        MundoAcao m=GromCombateTeste.arena(mago,true);CombateGrom b=GromCombateTeste.boss(m);b.pularApresentacao();
        Arma arma=new Arma(mago?"Cajado do Eco":"Lamina do Eco","Equipamento da caverna",12);m.getBolsa().adicionarItem(arma);m.getBolsa().equiparArma(arma.getNome());
        m.getBolsa().adicionarItem(new Pocao("Pocao de vida","Preparada antes da arena",40));
        m.getBolsa().adicionarItem(new Pocao("Pocao de vida","Preparada antes da arena",40));
        GromCombateTeste.CURA.usar(m.getHeroi()); // Preparacao do ensaio, antes do combate; nenhuma cura extra durante a luta.
        int recebidos=0,ataques=0,especiais=0,meditacoes=0,pocoes=0,mask=0,vidaFinal=m.getHeroi().getVida();double t=0,tiro=0,meditar=0,pulo=0,esquiva=0;
        Map<String,Integer> danoPorAtaque=new TreeMap<>();
        while(t<240&&m.getHeroi().personagemVivo()&&b.estado()!=CombateGrom.Estado.DERROTADO){
            double dt=1.0/120;t+=dt;tiro-=dt;meditar-=dt;pulo-=dt;esquiva-=dt;
            var c=m.getComandos();var heroi=m.getCorpo();var corpo=b.inimigo.corpo;
            mask|=1<<(b.fase()-1);
            int lado=heroi.centroX()<corpo.centroX()?-1:1;
            double alvo=corpo.centroX()+lado*(mago?310:86);
            if(reagir){
                if(b.estado()==CombateGrom.Estado.PREPARANDO&&b.tempo()>.22){
                    if(b.ataque()==CombateGrom.Ataque.SALTO)alvo=b.alvoX()+(heroi.centroX()<b.alvoX()?-210:210);
                    if(b.ataque()==CombateGrom.Ataque.GARRA&&!mago)alvo=corpo.centroX()+lado*255;
                }
                if(b.ataque()==CombateGrom.Ataque.SALTO&&b.estado()==CombateGrom.Estado.EXECUTANDO)alvo=b.alvoX()+(heroi.centroX()<b.alvoX()?-220:220);
                double melhor=alvo,nota=Double.POSITIVE_INFINITY;
                for(double candidato=75;candidato<1425;candidato+=25){
                    boolean seguro=true;
                    for(var r:b.raizes())if(r.idade>r.espera-.45&&r.idade<r.total&&Math.abs(candidato-r.x)<r.largura/2+34)seguro=false;
                    if(seguro){double custo=Math.abs(candidato-alvo)+Math.abs(candidato-heroi.centroX())*.3;if(custo<nota){nota=custo;melhor=candidato;}}
                }
                alvo=melhor;
                if(heroi.noChao&&pulo<=0){
                    boolean saltar=false;
                    for(var r:b.raizes())if(r.idade>r.espera-.22&&r.idade<r.espera+.18&&Math.abs(r.x-heroi.centroX())<70)saltar=true;
                    for(var p:m.getProjeteis())if(p.deGrom&&Math.abs(p.x-heroi.centroX())<135&&Math.abs(p.y-(heroi.y+30))<50)saltar=true;
                    if(b.estado()==CombateGrom.Estado.EXECUTANDO&&(b.ataque()==CombateGrom.Ataque.INVESTIDA&&Math.abs(corpo.centroX()-heroi.centroX())<250||b.ataque()==CombateGrom.Ataque.SALTO&&b.progresso()>.65))saltar=true;
                    if(saltar){c.pulo=true;pulo=1.0;}
                }
                if(b.estado()==CombateGrom.Estado.EXECUTANDO&&Math.abs(corpo.centroX()-heroi.centroX())<205&&esquiva<=0
                        &&(b.ataque()==CombateGrom.Ataque.GARRA||b.ataque()==CombateGrom.Ataque.INVESTIDA)){
                    c.esquiva=true;esquiva=.95;
                }
                if(m.getHeroi().getVida()<m.getHeroi().getVidaTotal()*.55&&pocoes<4){c.item=true;pocoes++;}
            }
            alvo=Math.max(85,Math.min(1415,alvo));
            c.esquerda=heroi.centroX()>alvo+12;c.direita=heroi.centroX()<alvo-12;
            // Para mirar sem alterar o modelo do jogador, aproxima-se sempre antes de conjurar.
            if(mago&&m.getDirecao()!=-lado){c.esquerda=lado>0;c.direita=lado<0;}
            c.defender=reagir&&heroi.noChao&&Math.abs(corpo.centroX()-heroi.centroX())<230
                    &&(b.ataque()==CombateGrom.Ataque.GARRA||b.ataque()==CombateGrom.Ataque.ESMAGAMENTO||b.ataque()==CombateGrom.Ataque.DUAS_MAOS||b.ataque()==CombateGrom.Ataque.INVESTIDA)
                    &&(b.estado()==CombateGrom.Estado.EXECUTANDO||b.estado()==CombateGrom.Estado.PREPARANDO&&b.progresso()>.6);
            if(c.defender&&!mago&&m.getDirecao()!=-lado){c.esquerda=lado>0;c.direita=lado<0;}
            if(!c.defender&&m.getAtaqueTempo()<0&&tiro<=0&&Math.abs(corpo.centroX()-heroi.centroX())<(mago?435:135)&&!b.pacifico()){
                int recurso=mago?((Mago)m.getHeroi()).getMana():((Guerreiro)m.getHeroi()).getFuria();
                if(recurso>=(mago?30:100)&&b.vulneravel()){c.especial=true;especiais++;tiro=.65;}
                else {c.ataque=true;ataques++;tiro=.43;}
            }
            if(mago&&((Mago)m.getHeroi()).getMana()<30&&meditar<=0&&(b.estado()==CombateGrom.Estado.RECUPERANDO||b.pacifico())){c.meditar=true;meditar=1.3;meditacoes++;}
            int vida=m.getHeroi().getVida();m.atualizar(dt);if(m.getHeroi().getVida()<vida){recebidos++;danoPorAtaque.merge(b.ataque().name(),vida-m.getHeroi().getVida(),Integer::sum);}
            if(!b.pacifico()||b.estado()==CombateGrom.Estado.MORRENDO)vidaFinal=m.getHeroi().getVida();
        }
        return new Resultado(mago,b.estado()==CombateGrom.Estado.DERROTADO,t,recebidos,vidaFinal,ataques,especiais,meditacoes,pocoes,Integer.bitCount(mask),danoPorAtaque);
    }
    public static void main(String[]args)throws Exception{
        var original=System.out;ArrayList<Resultado> resultados=new ArrayList<>();Resultado passivo;
        try(var silencio=new java.io.PrintStream(java.io.OutputStream.nullOutputStream())){
            System.setOut(silencio);for(boolean mago:new boolean[]{false,true})resultados.add(rodar(mago,true));passivo=rodar(false,false);
        }finally{System.setOut(original);}
        for(var r:resultados){System.out.println(r);if(!r.venceu()||r.segundos()<85||r.segundos()>180||r.fases()!=3)throw new AssertionError("Balanceamento fora da referencia do ensaio: "+r);}
        System.out.println("Sem reagir: "+passivo);
        if(passivo.venceu())throw new AssertionError("Bot sem defesa nao deveria vencer repetindo ataques");
    }
}
