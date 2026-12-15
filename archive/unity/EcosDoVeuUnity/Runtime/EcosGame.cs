using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using UnityEngine;
#if ENABLE_INPUT_SYSTEM
using UnityEngine.InputSystem;
#endif

namespace EcosDoVeu
{
    // Ponto de entrada Unity. O desenho usa as coordenadas logicas do jogo Java.
    // Nao exige montar objetos, Canvas, Animator ou Input Actions manualmente.
    public sealed class EcosGame : MonoBehaviour
    {
        private Map[] maps;private Atlas[] atlases;private Campaign game;
        private readonly Dictionary<string,Texture2D> textures=new Dictionary<string,Texture2D>();
        private string screen="menu",panel="",heroName="Herói",error="";
        private bool mage,hard,inputArmed=true,showEffects=true;
        private double cameraX,clock;private int introPage,lastMap=-1;private Vector2 inventoryScroll;
        private GUIStyle label,small,title,button,heading,center,healing;
        private AudioSource audioSource;private readonly Dictionary<string,AudioClip> sounds=new Dictionary<string,AudioClip>();
        private float volume=.25f; private bool lastSaveOK;
        private readonly string[] introduction={
            "Quando alguém morria em Eldoria, a família acendia uma lanterna e dizia seu nome. Do outro lado do Véu, era assim que os mortos encontravam o caminho de casa.",
            "Treze guardiões fecharam as passagens durante a guerra. Os nomes foram confiados a um livro. Malachar descobriu que apagar um nome apagava sua lembrança entre os vivos.",
            "Você acorda com cinzas nas mãos e a marca de um fecho na pele. Os sinos tocaram treze vezes. Encontre Lia na Vila de Eldoria e descubra sua parte no juramento."
        };
        private void Awake()
        {
            try
            {
                maps=LoadMaps();TextAsset data=Resources.Load<TextAsset>("Ecos/Data/Atlases");
                if(data==null)throw new InvalidOperationException("Atlases.json não encontrado.");
                atlases=JsonUtility.FromJson<AtlasFile>(data.text).atlases;
                audioSource=gameObject.AddComponent<AudioSource>();audioSource.playOnAwake=false;
                foreach(string name in new[]{"espada","magia","impacto","dano","cura","dash"})sounds[name]=MakeSound(name);
            }
            catch(Exception e){error="Não foi possível iniciar: "+e.Message;Debug.LogException(e);}
        }
        public static Map[] LoadMaps()
        {
            TextAsset data=Resources.Load<TextAsset>("Ecos/Data/Maps");
            if(data==null)throw new InvalidOperationException("Maps.json não encontrado. Copie a pasta EcosDoVeuUnity inteira para Assets.");
            MapsFile file=JsonUtility.FromJson<MapsFile>(data.text);
            if(file==null||file.maps==null||file.maps.Length!=8)throw new InvalidOperationException("A campanha precisa dos oito mapas.");
            return file.maps;
        }
        private void Update()
        {
            clock+=Time.unscaledDeltaTime;if(error!=""&&maps==null)return;
            if(Pressed(KeyCode.F11))Screen.fullScreen=!Screen.fullScreen;
            if(screen=="create")
            {
                if(Pressed(KeyCode.LeftArrow))mage=false;if(Pressed(KeyCode.RightArrow))mage=true;
                if(Pressed(KeyCode.Return))StartJourney();if(Pressed(KeyCode.Escape))screen="menu";return;
            }
            if(screen!="game"||game==null)return;
            if(Pressed(KeyCode.Escape)||PadPause())
            {panel=panel==""?"pause":"";Disarm();}
            if(panel!="")return;
            if(game.intro){if(Pressed(KeyCode.Return)||Pressed(KeyCode.Space)||PadConfirm())NextIntro();return;}
            if(game.dialog!="")
            {
                for(int i=0;i<5;i++)if(Pressed((KeyCode)((int)KeyCode.Alpha1+i)))Choose(i+1);
                if(Pressed(KeyCode.Return)||PadConfirm())Choose(1);return;
            }
            if(game.victory)return;
            if(!game.Alive){if(Pressed(KeyCode.Return)||PadConfirm()){game.Respawn();Disarm();}return;}
            if(Pressed(KeyCode.I)){panel="inventory";Disarm();return;}
            if(Pressed(KeyCode.O)){panel="journal";Disarm();return;}
            if(Pressed(KeyCode.M)){panel="map";Disarm();return;}
            if(Pressed(KeyCode.F5))Save();
            if(!inputArmed){if(ReleasedControls())inputArmed=true;return;}
            Commands c=game.input;
            c.left=Held(KeyCode.A)||Held(KeyCode.LeftArrow);c.right=Held(KeyCode.D)||Held(KeyCode.RightArrow);
            c.down=Held(KeyCode.S)||Held(KeyCode.DownArrow);c.run=Held(KeyCode.LeftShift)||Held(KeyCode.RightShift);c.defend=Held(KeyCode.L);
            c.jump|=Pressed(KeyCode.Space);c.releaseJump|=Released(KeyCode.Space);
            c.dash|=Pressed(KeyCode.LeftShift)||Pressed(KeyCode.RightShift);c.light|=Pressed(KeyCode.J);c.heavy|=Pressed(KeyCode.F);
            c.special|=Pressed(KeyCode.K);c.ice|=Pressed(KeyCode.U)&&game.mage;c.interact|=Pressed(KeyCode.E);c.potion|=Pressed(KeyCode.H);c.meditate|=Pressed(KeyCode.R);
#if ENABLE_INPUT_SYSTEM
            Gamepad pad=Gamepad.current;
            if(pad!=null)
            {
                Vector2 stick=pad.leftStick.ReadValue()+pad.dpad.ReadValue();c.left|=stick.x<-.25f;c.right|=stick.x>.25f;c.down|=stick.y<-.5f;
                c.run|=pad.buttonEast.isPressed;c.defend|=pad.leftTrigger.isPressed;c.jump|=pad.buttonSouth.wasPressedThisFrame;c.releaseJump|=pad.buttonSouth.wasReleasedThisFrame;
                c.dash|=pad.buttonEast.wasPressedThisFrame;c.light|=pad.buttonWest.wasPressedThisFrame;c.special|=pad.rightShoulder.wasPressedThisFrame;
                c.ice|=game.mage&&pad.rightTrigger.wasPressedThisFrame;c.heavy|=!game.mage&&pad.rightTrigger.wasPressedThisFrame;
                c.interact|=pad.buttonNorth.wasPressedThisFrame;c.potion|=pad.leftStickButton.wasPressedThisFrame;c.meditate|=pad.rightStickButton.wasPressedThisFrame;
                if(pad.leftShoulder.wasPressedThisFrame){panel="inventory";Disarm();return;}
                if(pad.selectButton.wasPressedThisFrame){panel="map";Disarm();return;}
            }
#endif
            game.Advance(Time.unscaledDeltaTime);
            if(game.sound!=""){AudioClip clip;if(sounds.TryGetValue(game.sound,out clip))audioSource.PlayOneShot(clip,volume);game.sound="";}
            double desired=Math.Max(0,Math.Min(game.map.width-1280,game.hero.Center-410));
            if(game.map.id!=lastMap){cameraX=desired;lastMap=game.map.id;}
            else cameraX+=(desired-cameraX)*(1-Math.Exp(-8*Time.unscaledDeltaTime));
        }
        private void OnApplicationFocus(bool focused){if(!focused&&game!=null&&screen=="game"){panel="pause";Disarm();}}
        private void OnDisable(){if(game!=null)game.ClearInput();}
        private void Disarm(){inputArmed=false;if(game!=null)game.ClearInput();}
        private void StartJourney()
        {
            game=new Campaign(maps,mage,heroName,hard);game.RequestSave=Save;
            screen="game";panel="";introPage=0;lastMap=-1;cameraX=0;Disarm();
        }
        private void NextIntro(){introPage++;if(introPage>=introduction.Length){game.intro=false;Disarm();}}
        private void Choose(int option){game.Choose(option);Disarm();}
        private void Save()
        {
            lastSaveOK=false;if(game==null)return;
            try{SaveStore.Write(SaveStore.DefaultPath,game.Export(),maps);lastSaveOK=true;}
            catch(Exception e){game.message="Não foi possível salvar: "+e.Message;Debug.LogWarning(game.message);}
        }
        private void Continue()
        {
            try{Campaign restored=Campaign.Restore(maps,SaveStore.Read(SaveStore.DefaultPath,maps));restored.RequestSave=Save;game=restored;screen="game";panel="";lastMap=-1;error="";Disarm();}
            catch(Exception e){error="Não foi possível carregar: "+e.Message;}
        }
        private void InitStyles()
        {
            if(label!=null)return;
            label=new GUIStyle(GUI.skin.label){fontSize=18,wordWrap=true};label.normal.textColor=new Color(.92f,.91f,.82f);
            small=new GUIStyle(label){fontSize=14};title=new GUIStyle(label){fontSize=42,fontStyle=FontStyle.Bold,alignment=TextAnchor.MiddleCenter};
            healing=new GUIStyle(label);healing.normal.textColor=new Color(.5f,1,.65f);
            heading=new GUIStyle(label){fontSize=25,fontStyle=FontStyle.Bold};center=new GUIStyle(label){alignment=TextAnchor.MiddleCenter};
            button=new GUIStyle(GUI.skin.button){fontSize=18,wordWrap=true};
        }
        private void OnGUI()
        {
            InitStyles();Matrix4x4 previous=GUI.matrix;Color old=GUI.color;
            float scale=Mathf.Min(Screen.width/1280f,Screen.height/720f);
            GUI.matrix=Matrix4x4.TRS(new Vector3((Screen.width-1280*scale)/2,(Screen.height-720*scale)/2,0),Quaternion.identity,new Vector3(scale,scale,1));
            try
            {
                Fill(new Rect(0,0,1280,720),new Color(.025f,.035f,.055f));
                if(maps==null){Text(70,100,1140,200,error,heading);return;}
                if(screen=="menu")DrawMenu();else if(screen=="create")DrawCreation();else if(game!=null)DrawGame();
            }
            finally{GUI.color=old;GUI.matrix=previous;}
        }
        private Texture2D Texture(string relative)
        {
            Texture2D t;if(textures.TryGetValue(relative,out t))return t;
            t=Resources.Load<Texture2D>("Ecos/Art/"+relative);textures[relative]=t;return t;
        }
        private void Fill(Rect r,Color color){Color old=GUI.color;GUI.color=color;GUI.DrawTexture(r,Texture2D.whiteTexture);GUI.color=old;}
        private void Text(float x,float y,float w,float h,string text,GUIStyle style=null){GUI.Label(new Rect(x,y,w,h),text,style??label);}
        private bool Button(float x,float y,float w,float h,string text){return GUI.Button(new Rect(x,y,w,h),text,button);}
        private void Window(float x,float y,float w,float h)
        {Fill(new Rect(x-2,y-2,w+4,h+4),new Color(.56f,.46f,.25f,.95f));Fill(new Rect(x,y,w,h),new Color(.025f,.05f,.075f,.96f));}
        private void Background(string theme,double offset)
        {
            string path=theme=="arquivo"?"ecos-v4/arquivo":theme=="campanario"?"ecos-v4/campanario":"ecos-v2/floresta-distante";
            Texture2D t=Texture(path);if(t==null)return;
            float scroll=(float)(offset*.14%1280);GUI.DrawTexture(new Rect(-scroll,0,1280,720),t,ScaleMode.ScaleAndCrop);
            if(scroll>0)GUI.DrawTexture(new Rect(1280-scroll,0,1280,720),t,ScaleMode.ScaleAndCrop);
            if(theme=="caverna"||theme=="arquivo")Fill(new Rect(0,0,1280,720),new Color(.01f,.015f,.05f,.35f));
        }
        private void DrawMenu()
        {
            Background("floresta",clock*14);Fill(new Rect(0,0,1280,720),new Color(0,0,0,.45f));
            Text(110,100,1060,70,"ECOS DO VÉU",title);Text(200,176,880,45,"A Guerra dos Treze Selos",new GUIStyle(center){fontSize=28});
            Window(420,270,440,294);
            if(Button(455,300,370,54,"Nova jornada")){screen="create";error="";}
            GUI.enabled=File.Exists(SaveStore.DefaultPath);if(Button(455,370,370,54,"Continuar jornada"))Continue();GUI.enabled=true;
            if(Button(455,440,370,54,"Sair")){
#if UNITY_EDITOR
                UnityEditor.EditorApplication.isPlaying=false;
#else
                Application.Quit();
#endif
            }
            Text(370,590,540,50,"Adaptação para Unity do seu projeto Java\nGuerreiro • Mago • oito áreas • três capítulos",center);
            if(error!="")Text(80,654,1120,55,error,small);
        }
        private void DrawCreation()
        {
            Background("floresta",0);Fill(new Rect(0,0,1280,720),new Color(0,0,0,.4f));Text(190,35,900,60,"Escolha seu caminho",title);
            ClassCard(false,180);ClassCard(true,670);
            Text(360,480,120,35,"Nome:");heroName=GUI.TextField(new Rect(480,480,420,40),heroName,40);
            hard=GUI.Toggle(new Rect(480,535,420,34),hard," Dificuldade elevada");
            if(Button(410,590,460,55,"Iniciar jornada"))StartJourney();
            if(Button(35,640,200,45,"Voltar"))screen="menu";
            Text(370,650,660,35,"Setas: escolher classe • Enter: iniciar",small);
        }
        private void ClassCard(bool isMage,float x)
        {
            Window(x,125,430,325);if(mage==isMage)Fill(new Rect(x,125,430,5),new Color(.95f,.72f,.25f));
            DrawHero(x+215,316,isMage,0,(int)(clock*5)%8,1,1.65f);
            Text(x+20,334,390,36,isMage?"MAGO":"GUERREIRO",center);
            Text(x+25,374,380,45,isMage?"100 vida • 22 ataque • 6 defesa • 60 mana":"120 vida • 28 ataque • 10 defesa • fúria",small);
            if(Button(x+45,411,340,34,mage==isMage?"Selecionado":"Escolher"))mage=isMage;
        }
        private float WX(double x){return (float)(x-cameraX);}
        private float WY(double y){return (float)y+100;}
        private void DrawGame()
        {
            Background(game.map.theme,cameraX);
            foreach(Block b in game.map.blocks)
            {
                float x=WX(b.x);if(x+b.w<0||x>1280)continue;
                Rect r=new Rect(x,WY(b.y),(float)b.w,(float)b.h);
                Fill(r,b.oneWay?new Color(.25f,.30f,.27f):new Color(.12f,.17f,.18f));Fill(new Rect(r.x,r.y,r.width,5),new Color(.34f,.45f,.27f));
                if(!b.oneWay)for(float tile=x+8;tile<x+b.w;tile+=64){if(tile< -70||tile>1280)continue;Fill(new Rect(tile,r.y+13,52,20),new Color(.17f,.22f,.23f));}
            }
            foreach(Point p in game.map.points)DrawPoint(p);
            foreach(Hazard h in game.hazards)
            {Fill(new Rect(WX(h.x-h.width/2),WY(h.wait>0?490:h.type=="tinta"?375:430),(float)h.width,h.wait>0?8:h.type=="tinta"?125:70),h.wait>0?new Color(1,.45f,.12f,.65f):new Color(.7f,.2f,.65f,.85f));}
            foreach(Enemy e in game.enemies)DrawEnemy(e);
            DrawPlayer();
            foreach(Projectile p in game.projectiles)
            {
                Color c=p.element=="fogo"?new Color(1,.4f,.1f):p.element=="gelo"?new Color(.3f,.9f,1):p.hostile?new Color(.9f,.3f,.65f):new Color(.6f,.6f,1);
                if(showEffects)Fill(new Rect(WX(p.x)-18,WY(p.y)-18,36,36),new Color(c.r,c.g,c.b,.2f));
                Fill(new Rect(WX(p.x)-7,WY(p.y)-7,p.element=="onda"?28:14,p.element=="onda"?23:14),c);
            }
            if(showEffects)foreach(Effect e in game.effects)
            {Color old=GUI.color;GUI.color=new Color(1,1,1,(float)(e.life/e.total));Text(WX(e.x)-70,WY(e.y)-20-(float)((e.total-e.life)*35),200,32,e.text,e.element=="cura"?healing:heading);GUI.color=old;}
            DrawHUD();
            if(game.intro)DrawIntro();else if(game.dialog!="")DrawDialog();else if(game.victory)DrawEnding();else if(!game.Alive)DrawDeath();
            if(panel!="")DrawPanel();
        }
        private void DrawPoint(Point p)
        {
            float x=WX(p.x),y=WY(p.y);if(x< -230||x>1500)return;
            if(p.id=="irmao"&&game.facts.Contains("tomas"))return;
            if(p.type=="npc"||p.type=="loja")
            {
                if(game.map.id==0)
                {
                    Fill(new Rect(x-105,y-170,210,170),new Color(.19f,.20f,.19f));Fill(new Rect(x-120,y-190,240,22),new Color(.10f,.14f,.16f));
                    Fill(new Rect(x-77,y-125,36,48),new Color(.95f,.68f,.27f));Fill(new Rect(x+42,y-125,36,48),new Color(.95f,.68f,.27f));
                }
                string id=p.id=="lia"||p.id=="irmao"?"mago":p.id;
                Texture2D t=Texture("ecos-v4/"+id);if(t!=null)GUI.DrawTexture(new Rect(x-t.width/4f,y-t.height/2f,t.width/2f,t.height/2f),t);
            }
            else if(!game.facts.Contains(p.id)||p.type=="saida"||p.type=="descanso"||p.type=="atalho")
            {
                Color color=p.type=="descanso"?new Color(1,.58f,.15f):p.type=="coleta"?new Color(.35f,.9f,.45f):new Color(.9f,.75f,.35f);
                Fill(new Rect(x-13,y-32,26,32),color);Fill(new Rect(x-7,y-26,14,12),new Color(.2f,.3f,.35f));
            }
            Point near=game.Nearby();if(near==p||p.type=="npc"||p.type=="loja"||p.type=="saida")
            {Window(x-110,y-114,220,near==p?62:35);Text(x-105,y-110,210,30,p.name,small);if(near==p)Text(x-105,y-80,210,26,"[E] Interagir",small);}
        }
        private void DrawEnemy(Enemy e)
        {
            if(!e.Alive&&e.death>=1)return;float x=WX(e.body.Center),y=WY(e.body.Bottom);if(x< -200||x>1480)return;
            Texture2D t=Texture("ecos-v4/"+e.type);if(t==null)return;
            Color old=GUI.color;GUI.color=e.Alive?(e.flash>0?new Color(1,.5f,.5f):Color.white):new Color(1,1,1,(float)Math.Max(0,1-e.death));
            Rect r=new Rect(x-t.width/4f,y-t.height/2f,t.width/2f,t.height/2f);
            if(e.direction<0)GUI.DrawTextureWithTexCoords(r,t,new Rect(1,0,-1,1));else GUI.DrawTexture(r,t);GUI.color=old;
            if(e.Alive)
            {
                Fill(new Rect(x-34,y-(float)e.body.h-20,68,5),Color.black);Fill(new Rect(x-34,y-(float)e.body.h-20,68f*e.hp/e.maxHP,5),new Color(.85f,.19f,.2f));
                if(e.state==AIState.Prepare)Text(x-15,y-(float)e.body.h-60,100,35,"!",heading);
                if(e.Boss){Window(380,142,520,50);Text(390,145,500,26,e.name,center);Fill(new Rect(395,178,490,6),new Color(.18f,.10f,.13f));Fill(new Rect(395,178,490f*e.hp/e.maxHP,6),new Color(.8f,.19f,.25f));}
            }
        }
        private void DrawPlayer()
        {
            int row=0,col=(int)(clock*5)%8;Body b=game.hero;
            if(!game.Alive){row=3;col=7;}
            else if(game.knockback>0){row=3;col=5;}
            else if(game.dash>0){row=3;col=3;}
            else if(game.attackTime>=0)
            {
                row=2;double time=game.attackTime;
                if(game.mage)col=!b.grounded?(time<.14?6:7):game.special?(time<.08?3:time<.14?4:time<.30?5:3):(time<.08?0:time<.14?1:time<.30?2:0);
                else col=Math.Min(7,(game.combo==3?5:game.combo==2?3:0)+(time<.12?0:time<.24?1:2));
            }
            else if(game.input.defend||game.meditationVisual>0){row=3;col=4;}
            else if(!b.grounded){row=3;col=b.vy<0?0:1;}
            else if(Math.Abs(b.vx)>12){row=1;col=(int)(clock*Math.Max(5,Math.Abs(b.vx)/22))%8;}
            Color old=GUI.color;if(game.invulnerable>0&&((int)(clock*16)%2)==0)GUI.color=new Color(1,1,1,.5f);
            float x=WX(b.Center),y=WY(b.Bottom);
            bool extra=game.attackTime>=0&&(game.heavy||game.special||!game.mage&&game.combo==3);
            if(extra)
            {
                Texture2D t=Texture(game.mage?"ecos-v4/mago-conjuracoes":"ecos-v4/guerreiro-golpes");
                int lane=game.heavy?0:game.mage&&game.Element=="fogo"?0:1;
                int frame=game.attackTime<game.Preparation*.5?0:game.attackTime<game.Preparation?1:game.attackTime<game.ActiveEnd?2:3;
                if(t!=null)DrawCrop(new Rect(x-55,y-107,110,110),t,new Rect(frame*220,lane*220,220,220),game.direction);
            }
            else DrawHero(x,y,game.mage,row,col,game.direction,1);
            GUI.color=old;
            if(game.ActiveAttack&&!game.mage&&showEffects)
            {double reach=game.special?145:game.heavy?112:84;Fill(new Rect(WX(game.direction<0?b.Center-reach:b.Center),WY(b.y+15),(float)reach,9),new Color(1,.83f,.4f,.60f));}
            if(game.input.defend&&game.energy>=15)Fill(new Rect(x+game.direction*22-3,y-56,6,45),new Color(.4f,.8f,1,.6f));
        }
        private void DrawHero(float x,float bottom,bool isMage,int row,int col,int direction,float multiplier)
        {
            Atlas atlas=atlases[isMage?1:0];Frame frame=atlas.frames[row*8+col];Texture2D t=Texture("ecos-v2/"+atlas.name+"-atlas");if(t==null)return;
            float scale=(float)atlas.scale*multiplier;
            float left=direction>0?x-frame.anchorX*scale:x-(frame.w-frame.anchorX)*scale;
            DrawCrop(new Rect(left,bottom-frame.anchorY*scale,frame.w*scale,frame.h*scale),t,new Rect(frame.x,frame.y,frame.w,frame.h),direction);
        }
        private void DrawCrop(Rect dest,Texture2D t,Rect source,int facing)
        {
            Rect uv=new Rect(source.x/t.width,1-(source.y+source.height)/t.height,source.width/t.width,source.height/t.height);
            if(facing<0){uv.x+=uv.width;uv.width=-uv.width;}GUI.DrawTextureWithTexCoords(dest,t,uv,true);
        }
        private void DrawHUD()
        {
            Window(18,16,380,110);Text(32,23,350,28,game.name+" • "+(game.mage?"MAGO":"GUERREIRO")+" • NV "+game.level,heading);
            Bar(32,59,350,16,(float)game.hp/game.maxHP,new Color(.86f,.17f,.26f),"Vida "+game.hp+"/"+game.maxHP);
            Bar(32,83,230,12,game.resource/(game.mage?60f:100f),game.mage?new Color(.25f,.5f,.95f):new Color(.95f,.6f,.15f),(game.mage?"Mana ":"Fúria ")+game.resource);
            Text(272,80,115,27,game.coins+" moedas",small);Text(32,102,340,22,"XP "+game.xp+" • Energia "+(int)game.energy+"/100",small);
            Window(910,16,350,96);Text(924,25,320,38,game.map.name,heading);Text(924,66,320,38,game.Objective(),small);
            Window(18,137,840,43);Text(30,144,816,33,game.message,small);
            Window(18,650,1244,52);Text(32,659,1210,38,"A/D mover • Espaço pular • Shift esquivar/correr • J leve • F forte • K especial • U gelo\nL defender • E interagir • H poção • R meditar • I inventário • O diário • M mapa • Esc pausa • F5 salvar",small);
        }
        private void Bar(float x,float y,float w,float h,float value,Color color,string text)
        {Fill(new Rect(x,y,w,h),new Color(.1f,.12f,.16f));Fill(new Rect(x,y,w*Mathf.Clamp01(value),h),color);Text(x+4,y-3,w,24,text,small);}
        private void Dim(){Fill(new Rect(0,0,1280,720),new Color(0,0,0,.65f));}
        private void DrawIntro()
        {Dim();Window(220,210,840,300);Text(250,230,780,48,"A noite sem nomes",heading);Text(250,295,780,120,introduction[Math.Min(introPage,2)]);if(Button(700,438,320,48,"Continuar [Enter]"))NextIntro();}
        private void DrawDialog()
        {
            Dim();string[] options=game.Options();float h=165+options.Length*49;Window(180,680-h,920,h);
            Text(205,700-h,870,100,game.message);
            for(int i=0;i<options.Length;i++){int n=i+1;if(Button(205,800-h+i*49,870,43,n+"  "+options[i])){Choose(n);break;}}
        }
        private void DrawDeath()
        {Dim();Window(330,230,620,230);Text(360,250,560,50,"O VÉU CHAMA",title);Text(370,316,540,55,"Você perdeu a batalha. Voltar ao descanso custa 15% das moedas.");if(Button(390,392,500,45,"Voltar ao checkpoint [Enter]")){game.Respawn();Disarm();}}
        private void DrawEnding()
        {Dim();Window(230,200,820,330);Text(265,222,750,50,"O LIVRO DOS NOMES",title);Text(265,295,750,130,game.message);if(Button(415,448,450,48,"Voltar ao menu")){screen="menu";game.ClearInput();}}
        private void DrawPanel()
        {
            Dim();Window(240,110,800,500);Text(270,125,740,45,panel=="pause"?"Jornada pausada":panel=="inventory"?"Inventário":panel=="journal"?"Diário":"Mapa das conexões",heading);
            if(panel=="pause")
            {
                if(Button(430,190,420,48,"Continuar")){panel="";Disarm();}
                if(Button(430,250,420,48,"Salvar progresso")){Save();if(lastSaveOK)game.message="Progresso salvo.";}
                hard=GUI.Toggle(new Rect(430,320,420,30),game.hard," Dificuldade elevada");game.hard=hard;
                showEffects=GUI.Toggle(new Rect(430,355,420,30),showEffects," Efeitos de combate");
                Text(430,395,150,30,"Volume dos efeitos",small);volume=GUI.HorizontalSlider(new Rect(600,406,250,25),volume,0,1);
                if(Button(430,460,420,48,"Salvar e voltar ao menu")){Save();if(lastSaveOK){screen="menu";panel="";}}
            }
            else if(panel=="inventory")
            {
                inventoryScroll=GUI.BeginScrollView(new Rect(265,185,750,330),inventoryScroll,new Rect(0,0,725,Math.Max(300,game.items.Count*48)));
                for(int i=0;i<game.items.Count;i++){Item item=game.items[i];if(Button(0,i*48,705,42,(i==game.equipped?"[Equipada] ":"")+item.name+"  "+(item.type=="arma"?"+"+item.value+" ataque":"+"+item.value+" vida"))){game.UseItem(i);break;}}
                GUI.EndScrollView();
            }
            else if(panel=="journal")
            {string[] entries=game.Journal();for(int i=0;i<entries.Length;i++)Text(270,190+i*46,740,44,entries[i]);}
            else
            {Text(275,190,730,330,"Vila de Eldoria: acesso à Floresta.\nFloresta: acessos à Vila, Caverna e Ruínas.\nCaverna do Eco: rota opcional de resgate e memória.\nRuínas: atalho à Vila e acesso ao Santuário de Grom.\nSantuário: primeiro selo; passagem para os Canais.\nCanais do Sino: acesso ao Campanário Submerso.\nCampanário: segundo selo; passagem para o Arquivo.\nArquivo do Breu: terceiro selo e conclusão.\n\nCada selo libera a próxima etapa da campanha.");}
            if(Button(760,540,240,44,"Fechar [Esc]")){panel="";Disarm();}
        }
        private static bool Held(KeyCode key){return ReadKey(key,0);}
        private static bool Pressed(KeyCode key){return ReadKey(key,1);}
        private static bool Released(KeyCode key){return ReadKey(key,2);}
        private static bool ReadKey(KeyCode code,int kind)
        {
#if ENABLE_INPUT_SYSTEM
            Keyboard keyboard=Keyboard.current;if(keyboard==null)return false;
            string name=code==KeyCode.Return?"Enter":code.ToString();if(name.StartsWith("Alpha"))name="Digit"+name.Substring(5);
            Key key;if(!Enum.TryParse<Key>(name,true,out key))return false;
            var control=keyboard[key];return kind==0?control.isPressed:kind==1?control.wasPressedThisFrame:control.wasReleasedThisFrame;
#elif ENABLE_LEGACY_INPUT_MANAGER
            return kind==0?Input.GetKey(code):kind==1?Input.GetKeyDown(code):Input.GetKeyUp(code);
#else
            return false;
#endif
        }
        private static bool PadPause()
        {
#if ENABLE_INPUT_SYSTEM
            return Gamepad.current!=null&&Gamepad.current.startButton.wasPressedThisFrame;
#else
            return false;
#endif
        }
        private static bool PadConfirm()
        {
#if ENABLE_INPUT_SYSTEM
            return Gamepad.current!=null&&Gamepad.current.buttonSouth.wasPressedThisFrame;
#else
            return false;
#endif
        }
        private static bool ReleasedControls()
        {
            foreach(KeyCode code in new[]{KeyCode.A,KeyCode.D,KeyCode.LeftArrow,KeyCode.RightArrow,KeyCode.Space,KeyCode.J,KeyCode.F,KeyCode.K,KeyCode.U,KeyCode.L,KeyCode.E,KeyCode.H,KeyCode.R,KeyCode.LeftShift,KeyCode.RightShift})if(Held(code))return false;
#if ENABLE_INPUT_SYSTEM
            Gamepad p=Gamepad.current;if(p!=null&&(p.leftStick.ReadValue().sqrMagnitude>.0625f||p.dpad.ReadValue().sqrMagnitude>0||p.buttonSouth.isPressed||p.buttonEast.isPressed||p.buttonWest.isPressed||p.buttonNorth.isPressed||p.leftTrigger.isPressed||p.rightTrigger.isPressed||p.leftShoulder.isPressed||p.rightShoulder.isPressed))return false;
#endif
            return true;
        }
        private static AudioClip MakeSound(string name)
        {
            int count=6000;float[] samples=new float[count];float frequency=name=="magia"?520:name=="cura"?780:name=="dano"?100:name=="dash"?240:180;
            for(int i=0;i<count;i++){float t=i/24000f;float envelope=1-i/(float)count;samples[i]=Mathf.Sin(2*Mathf.PI*(frequency*t+180*t*t))*envelope*envelope*.2f;}
            AudioClip clip=AudioClip.Create("Ecos_"+name,count,1,24000,false);clip.SetData(samples,0);return clip;
        }
        private void OnDestroy(){foreach(AudioClip clip in sounds.Values)if(clip!=null)Destroy(clip);}
    }
}
