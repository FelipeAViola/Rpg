package view.util;

import javax.sound.sampled.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Efeitos sintetizados originalmente, sem arquivos ou dependencias externas. */
public final class AudioEcos {
    private static boolean ativo=true;
    private static volatile float volumeEfeitos=.7f, volumeMusica=.12f;
    private static volatile String contexto="";
    private static Clip trilha;
    private static final ExecutorService audio=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"ecos-audio");t.setDaemon(true);return t;});
    private static final AtomicBoolean ocupado=new AtomicBoolean();
    private AudioEcos(){ }
    public static boolean isAtivo(){return ativo;}
    public static synchronized void setAtivo(boolean valor){ativo=valor;aplicarVolumeTrilha();}
    public static float getVolumeEfeitos(){return volumeEfeitos;}
    public static float getVolumeMusica(){return volumeMusica;}
    public static void setVolumeEfeitos(float volume){validarVolume(volume);volumeEfeitos=volume;}
    public static synchronized void setVolumeMusica(float volume){validarVolume(volume);volumeMusica=volume;aplicarVolumeTrilha();}
    private static void validarVolume(float v){if(!Float.isFinite(v)||v<0||v>1)throw new IllegalArgumentException("Volume deve ficar entre 0 e 1");}
    public static void tocar(String evento) {
        if(!ativo||volumeEfeitos==0||evento.isEmpty()||audio.isShutdown()||!ocupado.compareAndSet(false,true))return;
        audio.submit(()->{
            float hz=22050;
            int tamanho=switch(evento) {
                case "porta" -> 4700;
                case "descansar","preparar" -> 5900;
                case "comer" -> 3900;
                default -> evento.startsWith("grom-")?6600:2600;
            };
            byte[] buffer=new byte[tamanho];
            double frequencia=switch(evento){case "magia","magia-arcano"->660;case "magia-fogo"->175;case "magia-gelo"->1040;case "cura"->880;case "dano","morte"->100;case "chefe"->70;case "passo"->65;case "pulo"->390;case "aterrissar"->82;case "menu"->480;default->240;};
            frequencia=switch(evento){case "porta"->92;case "descansar"->155;case "preparar"->310;case "comer"->122;default->frequencia;};
            if(evento.startsWith("grom-"))frequencia=evento.equals("grom-rugido")?52:evento.equals("grom-impacto")?42:evento.equals("grom-espinho")?430:evento.equals("grom-veneno")?185:145;
            for(int i=0;i<tamanho;i++){
                double t=i/(double)tamanho;
                double textura=evento.equals("espada")?Math.sin(i*1.73)*.4:evento.startsWith("grom-")?(Math.sin(i*1.73)+Math.sin(i*2.31))*.25:0;
                double onda=Math.sin(2*Math.PI*frequencia*(1-t*.5)*i/hz);
                double envelope=Math.pow(1-t,2);
                switch(evento) {
                    case "porta","comer" -> {
                        textura+=.24*Math.sin(i*.78)*Math.cos(i*2.13);
                        onda*=.46;
                        envelope*=Math.min(1,t*16);
                    }
                    case "descansar" -> {
                        onda=.35*(onda+.32*Math.sin(2*Math.PI*233*i/hz));
                        envelope*=Math.min(1,t*9);
                    }
                    case "preparar" -> {
                        onda=.25*onda+.2*Math.sin(2*Math.PI*725*i/hz);
                        envelope*=.4+.6*Math.pow(Math.sin(t*3*Math.PI),4);
                    }
                    default -> { }
                }
                buffer[i]=(byte)((onda+textura)*envelope*30*volumeEfeitos);
            }
            AudioFormat formato=new AudioFormat(hz,8,1,true,false);
            try(SourceDataLine linha=AudioSystem.getSourceDataLine(formato)){linha.open(formato,tamanho);linha.start();linha.write(buffer,0,buffer.length);linha.drain();}
            catch(LineUnavailableException|IllegalArgumentException ignorado){/* Jogo continua sem dispositivo de audio. */}
            finally { ocupado.set(false); }
        });
    }
    /** Pequenas trilhas originais sintetizadas: vila, exploracao, caverna e chefe. */
    public static void atualizarAmbiente(String regiao,boolean chefe){
        String chave=chefe?"chefe":regiao.equals("vila")?"vila":regiao.equals("caverna")?"caverna":"floresta";
        if(audio.isShutdown()||chave.equals(contexto))return;
        contexto=chave;
        audio.submit(()->{
            int hz=22050,amostras=hz*8;byte[] pcm=new byte[amostras*2];
            double[] notas=chave.equals("vila")?new double[]{196,246.94,293.66,246.94,220,196,164.81,196}
                :chave.equals("chefe")?new double[]{110,130.81,110,146.83,103.83,130.81,146.83,110}
                :new double[]{146.83,174.61,220,196,130.81,164.81,196,174.61};
            for(int i=0;i<amostras;i++){
                double segundos=i/(double)hz;int n=(int)(segundos*(chave.equals("chefe")?2:1))%8;
                double fase=segundos%1,envelope=Math.min(1,fase*10)*Math.min(1,(1-fase)*5);
                double pad=Math.sin(2*Math.PI*73.416*segundos)*.22+Math.sin(2*Math.PI*110*segundos)*.12;
                double melodia=Math.sin(2*Math.PI*notas[n]*segundos)*envelope*.3;
                short valor=(short)((pad+melodia)*10000);pcm[i*2]=(byte)valor;pcm[i*2+1]=(byte)(valor>>8);
            }
            if(!chave.equals(contexto)||audio.isShutdown())return;
            try{
                Clip nova=AudioSystem.getClip();nova.open(new AudioFormat(hz,16,1,true,false),pcm,0,pcm.length);
                synchronized(AudioEcos.class){
                    if(!chave.equals(contexto)||audio.isShutdown()){nova.close();return;}
                    if(trilha!=null)trilha.close();trilha=nova;aplicarVolumeTrilha();
                }
            }catch(LineUnavailableException|IllegalArgumentException ignorado){/* Sem dispositivo, preserva a jogabilidade. */}
        });
    }
    private static void aplicarVolumeTrilha(){
        if(trilha==null)return;
        if(!ativo||volumeMusica<=0){trilha.stop();return;}
        if(trilha.isControlSupported(FloatControl.Type.MASTER_GAIN)){
            FloatControl ganho=(FloatControl)trilha.getControl(FloatControl.Type.MASTER_GAIN);
            ganho.setValue(Math.max(ganho.getMinimum(),Math.min(ganho.getMaximum(),(float)(20*Math.log10(volumeMusica)))));
        }
        if(!trilha.isRunning())trilha.loop(Clip.LOOP_CONTINUOUSLY);
    }
    public static synchronized void encerrar(){contexto="";if(trilha!=null){trilha.close();trilha=null;}audio.shutdownNow();}
}
