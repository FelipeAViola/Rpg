class_name EcosClassic
extends RefCounted
## Fluxo por turnos de GerenciadorJogo.java; separado da campanha de ação.
var mage=false
var hero_name="Herói"
var hp=120
var max_hp=120
var attack=28
var defense=10
var resource=0
var xp=0
var level=1
var room=0
var state="exploration"
var enemy={}
var turns=0
var inventory=["pocao","pocao"]
var log_text="A jornada começa na Clareira Inicial."
var rng=RandomNumberGenerator.new()
const ROOMS=["Clareira Inicial","Floresta dos Ossos","Ruínas Esquecidas","Cripta Sombria","Santuário Perdido","Portão Infernal","Covil do Dragão"]

func _init(is_mage: bool=false,player_name: String="Herói"):
	mage=is_mage; hero_name=player_name; rng.randomize()
	max_hp=100 if mage else 120; hp=max_hp; attack=22 if mage else 28; defense=6 if mage else 10; resource=60 if mage else 0

func advance_room():
	if state!="exploration" or room>=6: return
	room+=1
	if room in [2,4]:
		inventory.append("pocao" if rng.randf()<0.7 else "mana"); log_text="Um baú antigo revelou um novo item."
	else:
		var stats={1:[40,5,8,20,"Ossada","esqueleto"],3:[70,10,12,45,"Morvan","necromante"],5:[120,18,20,80,"Belzebu","demonio"],6:[200,25,30,200,"Ignis","dragao"]}[room]
		enemy={"hp":stats[0],"max_hp":stats[0],"defense":stats[1],"attack":stats[2],"xp":stats[3],"name":stats[4],"type":stats[5],"charge":0}
		state="battle"; turns=0; log_text=enemy.name+" bloqueia o caminho!"

func act(kind: String):
	if state!="battle": return
	var damage=attack
	match kind:
		"special":
			if resource<(30 if mage else 100): log_text="Recurso insuficiente; seu turno foi preservado."; return
			resource-=30 if mage else 100; damage+=25 if mage else 15
		"meditate":
			if not mage or resource>=60: log_text="Não é necessário meditar agora."; return
			resource=mini(60,resource+30); log_text="Você recuperou 30 mana."; _enemy_turn(); return
		"blood":
			var cost=maxi(1,int(max_hp/10))
			if hp<=cost: log_text="Vida insuficiente para o golpe de sangue."; return
			hp-=cost; damage+=cost*2
		"flee":
			if room==6: log_text="O Dragão bloqueia a fuga!"; return
			if rng.randf()<0.5: state="exploration"; enemy={}; log_text="Você conseguiu fugir."; return
			log_text="A fuga falhou."; _enemy_turn(); return
		_:
			if not mage: resource=mini(100,resource+20)
	var loss=maxi(1,damage-int(enemy.defense)); enemy.hp=maxi(0,enemy.hp-loss); log_text="Seu golpe causou %d de dano."%loss
	if enemy.hp<=0:
		xp+=enemy.xp
		var desired=4 if xp>=130 else (3 if xp>=80 else (2 if xp>=30 else 1))
		while level<desired: level+=1; max_hp+=20; attack+=8; defense+=3; hp=max_hp
		state="victory" if room==6 else "exploration"; log_text+=" Inimigo derrotado! +%d XP."%enemy.xp
	else: _enemy_turn()

func _enemy_turn():
	turns+=1
	var damage=int(enemy.attack)
	if turns%3==0:
		match enemy.type:
			"esqueleto": damage+=4
			"necromante": damage+=8; enemy.hp=mini(enemy.max_hp,enemy.hp+int(damage/2))
			"demonio": damage+=20
			"dragao":
				if enemy.charge>=3: damage+=40; enemy.charge=0
				else: damage=0
	else:
		if enemy.type=="dragao": enemy.charge=mini(3,enemy.charge+1)
	if damage>0:
		var loss=maxi(1,damage-defense); hp=maxi(0,hp-loss); log_text+=" Você recebeu %d de dano."%loss
		if not mage: resource=mini(100,resource+10)
	if hp<=0: state="defeat"; log_text="Sua vida chegou a zero. A jornada termina aqui."

func use_item(index: int):
	if index<0 or index>=inventory.size() or state in ["defeat","victory"]: return
	if inventory[index]=="pocao":
		if hp>=max_hp: log_text="Vida cheia. Poção preservada."; return
		hp=mini(max_hp,hp+30); log_text="Você recuperou 30 de vida."
	else:
		if not mage or resource>=60: log_text="A essência foi preservada."; return
		resource=mini(60,resource+30); log_text="Você recuperou 30 mana."
	inventory.remove_at(index)
	if state=="battle": _enemy_turn()
