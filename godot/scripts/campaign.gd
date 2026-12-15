class_name EcosCampaign
extends RefCounted
## Campanha lateral. Estado independente da interface e dos nós de desenho.
const BODY = preload("res://scripts/body.gd")
var maps: Array = []
var map_data: Dictionary = {}
var hero = BODY.new(150, 420)
var input: Dictionary = {}
var enemies: Array = []
var projectiles: Array = []
var hazards: Array = []
var effects: Array = []
var facts: Dictionary = {}
var defeated: Dictionary = {}
var hits: Dictionary = {}
var items: Array = []
var mage = false
var hard = false
var intro = true
var victory = false
var hero_name = "Herói"
var message = "Os sinos tocaram treze vezes. Encontre Lia, a cronista de Eldoria."
var dialog = ""
var hp: int
var max_hp: int
var attack: int
var defense: int
var resource: int
var xp = 0
var level = 1
var coins = 35
var deaths = 0
var equipped = 0
var direction = 1
var combo = 0
var checkpoint = 0
var checkpoint_x = 1550.0
var checkpoint_y = 440.0
var energy = 100.0
var invulnerable = 0.0
var dash = 0.0
var dash_cooldown = 0.0
var attack_time = -1.0
var meditation_visual = 0.0
var knockback = 0.0
var knock_velocity = 0.0
var hitstop = 0.0
var shake = 0.0
var special = false
var heavy = false
var ice = false
var fired = false
var combo_time = 0.0
var meditation = 0.0
var ai_reservation = 0.0
var pending = 0.0
var pending_type = 0
var attack_damage = 0
var accumulator = 0.0
var sound = ""
var save_requested: Callable
const EVENTS = ["jump", "release_jump", "light", "heavy", "special", "ice", "dash", "interact", "potion", "meditate"]

func _init(is_mage: bool = false, player_name: String = "Herói", difficult: bool = false):
	maps = JSON.parse_string(FileAccess.get_file_as_string("res://data/maps.json")).maps
	mage = is_mage; hero_name = player_name.strip_edges().left(40)
	if hero_name.is_empty(): hero_name = "Herói"
	hard = difficult; max_hp = 100 if mage else 120; hp = max_hp
	attack = 22 if mage else 28; defense = 6 if mage else 10; resource = 60 if mage else 0
	items.append({"name": "Cajado de aprendiz" if mage else "Espada de viajante", "description": "Arma inicial", "type": "arma", "value": 4})
	add_potion(); add_potion(); clear_input(); load_map(0, 150, 440)

func clear_events():
	for event in EVENTS: input[event] = false

func clear_input():
	for key in ["left", "right", "run", "defend", "down"]: input[key] = false
	clear_events(); pending = 0; hero.vx = 0; hero.release_jump()

func alive() -> bool: return hp > 0
func decided_grom() -> bool: return facts.has("restaurou") or facts.has("libertou")
func preparation() -> float: return 0.30 if heavy else (0.14 if mage else 0.12)
func active_end() -> float: return 0.43 if heavy else 0.30
func duration() -> float: return 0.83 if heavy else (0.62 if special else (0.50 if combo == 3 else 0.42))
func active_attack() -> bool: return attack_time >= preparation() and attack_time <= active_end()
func element() -> String: return "gelo" if ice else ("fogo" if special else "arcano")
func weapon_bonus() -> int: return int(items[equipped].value) if equipped >= 0 and equipped < items.size() else 0

func advance(dt: float):
	if not is_finite(dt) or dt <= 0: return
	accumulator += minf(dt, 0.1)
	while accumulator + 1e-10 >= 1.0 / 120.0:
		_step(1.0 / 120.0); accumulator = maxf(0, accumulator - 1.0 / 120.0)

func _step(dt: float):
	if intro or not dialog.is_empty() or victory:
		clear_events(); return
	if input.light or input.heavy or input.special or input.ice:
		if pending <= 0:
			pending_type = 4 if input.ice else (3 if input.special else (2 if input.heavy else 1)); pending = 0.10
		for key in ["light", "heavy", "special", "ice"]: input[key] = false
	shake = maxf(0, shake - dt); meditation_visual = maxf(0, meditation_visual - dt)
	if hitstop > 0:
		hitstop = maxf(0, hitstop - dt); return
	invulnerable = maxf(0, invulnerable - dt); dash = maxf(0, dash - dt); dash_cooldown = maxf(0, dash_cooldown - dt)
	ai_reservation = maxf(0, ai_reservation - dt); energy = minf(100, energy + dt * (6 if input.defend else 22)); combo_time -= dt
	if not alive(): clear_events(); return
	if input.dash and knockback <= 0 and dash_cooldown <= 0 and energy >= 25:
		energy -= 25; dash = 0.17; invulnerable = maxf(invulnerable, 0.07); dash_cooldown = 0.55; attack_time = -1; pending = 0; sound = "dash"
	if input.jump and knockback <= 0:
		if input.down: hero.drop()
		else: hero.jump()
	if input.release_jump: hero.release_jump()
	var axis = int(input.right) - int(input.left)
	if axis != 0 and dash <= 0 and attack_time < 0: direction = axis
	var speed = 290 if input.run and energy > 10 else 205
	if input.run and axis != 0: energy = maxf(0, energy - 12 * dt)
	hero.move(axis * speed * (0.4 if input.defend else 1.0) * (0.66 if attack_time >= 0 else 1.0), dt)
	if dash > 0: hero.vx = direction * (720 if mage else 640)
	if knockback > 0: knockback -= dt; hero.vx = knock_velocity
	hero.step(dt, map_data.blocks); hero.x = clampf(hero.x, 0, map_data.width - hero.w)
	if hero.y > 660:
		hurt(30, hero.center(), true); hero.reposition(maxf(100, hero.x - 200), 300); invulnerable = 1.4
	if pending > 0 and attack_time < 0 and dash <= 0 and knockback <= 0:
		var kind = pending_type; pending = 0; start_attack(kind >= 3, kind == 4, kind == 2)
	pending = maxf(0, pending - dt); _update_attack(dt)
	if input.potion: use_potion()
	if input.meditate and mage and meditation <= 0:
		meditation_visual = 0.65; meditation = 1.2; resource = mini(60, resource + 30); message = "Meditação: +30 mana. Você continua vulnerável."; effect(hero.center(), hero.y, "+MANA", "cura")
	meditation = maxf(0, meditation - dt)
	for enemy in enemies: _update_ai(enemy, dt)
	_update_projectiles(dt)
	for hazard in hazards:
		hazard.wait -= dt
		if hazard.wait <= 0:
			hazard.life -= dt
			var top = 375 if hazard.type == "tinta" else 430
			if hero.overlap(hazard.x - hazard.width / 2, top, hazard.width, 500 - top): hurt(32, hazard.x, false)
	hazards = hazards.filter(func(h): return h.life > 0)
	for item in effects: item.life -= dt
	effects = effects.filter(func(e): return e.life > 0)
	if input.interact: interact()
	clear_events()

func start_attack(is_special: bool, freeze: bool, is_heavy: bool):
	if is_special and resource < (30 if mage else 100):
		message = "Precisa de 30 mana. R medita." if mage else "Fúria insuficiente. Ataques geram fúria."; return
	attack_damage = attack + ((25 if mage else 15) if is_special else 0) + weapon_bonus()
	if is_special: resource -= 30 if mage else 100
	elif not mage: resource = mini(100, resource + 20)
	combo = combo % 3 + 1 if not is_special and not is_heavy and combo_time > 0 else 1; combo_time = 0.75
	if combo == 3 and not is_special: attack_damage = int(attack_damage * 1.3)
	if is_heavy: attack_damage = int(attack_damage * 1.75)
	attack_time = 0; special = is_special; heavy = is_heavy; ice = freeze; fired = false; hits.clear(); sound = "magia" if mage else "espada"

func _update_attack(dt: float):
	if attack_time < 0: return
	attack_time += dt
	if mage:
		if attack_time >= preparation() and not fired:
			fired = true
			var projectile = make_projectile(hero.center() + direction * 24, hero.y + 21, direction * (440 if special else 530), 0, attack_damage, false, element())
			projectile.life = 0.9
			if clear_line(hero.center(), hero.y + 21, projectile.x, projectile.y): projectiles.append(projectile)
	elif active_attack():
		var reach = 145 if special else (112 if heavy else 84)
		var start = hero.center() - reach if direction < 0 else hero.center()
		for enemy in enemies:
			if enemy.hp > 0 and enemy.body.overlap(start, hero.y - 12, reach, hero.h + 24) and clear_line(hero.center(), hero.y + 24, enemy.body.center(), enemy.body.y + enemy.body.h / 2) and not hits.has(enemy.id):
				hits[enemy.id] = true; hit(enemy, attack_damage, "fisico")
	if attack_time >= duration(): attack_time = -1; combo_time = 0.75

func reward(amount: int):
	xp += amount
	var desired = 4 if xp >= 130 else (3 if xp >= 80 else (2 if xp >= 30 else 1))
	while level < desired:
		level += 1; attack += 8; defense += 3; max_hp += 20; hp = max_hp; effect(hero.center(), hero.y, "NÍVEL %d" % level, "cura")

func hit(enemy: Dictionary, damage: int, kind: String):
	if enemy.hp <= 0: return
	if enemy.type == "escudo" and enemy.state != "recover" and signf(hero.center() - enemy.body.center()) == enemy.direction: damage = int(damage * 0.45)
	var loss = mini(enemy.hp, maxi(1, damage - int(enemy.defense))); enemy.hp -= loss; enemy.flash = 0.12
	var strong = heavy or special or combo == 3
	if kind != "queimadura" and enemy.stun_protection <= 0:
		enemy.state = "stunned"; enemy.time = 0.23 if strong else 0.14; enemy.stun_protection = enemy.time + 0.65; enemy.charge = 0
		enemy.impulse = signf(enemy.body.center() - hero.center()) * (260 if strong else 150) * (0.25 if enemy.boss else 1.0)
	if kind != "queimadura": hitstop = 0.045 if strong else 0.016; shake = 0.16 if strong else 0.065
	if kind == "gelo": enemy.slow = 3.0
	if kind == "fogo": enemy.burn = 2.0
	effect(enemy.body.center(), enemy.body.y, "-%d" % loss, kind); sound = "impacto"
	if enemy.hp <= 0 and not enemy.rewarded:
		enemy.rewarded = true; enemy.state = "dead"; enemy.death = 0.0; defeated[enemy.id] = true
		reward(enemy.xp); coins += 90 if enemy.boss else (45 if enemy.type == "miniboss" else 10)
		effect(enemy.body.center(), enemy.body.y, "+%d XP" % enemy.xp, "cura", 1.4)
		if enemy.boss:
			if enemy.id == "grom": facts.grom = true
			hazards.clear()
			for p in projectiles:
				if p.hostile: p.life = 0
			message = "Grom: os selos eram fechaduras. Examine o primeiro selo." if enemy.id == "grom" else ("Véspera: cada toque apagava um nome. Escute o segundo selo." if enemy.id == "vespera" else "Arquivista: escolha quem terá o direito de lembrar.")
			save()
		elif enemy.type == "miniboss": message = "A Sentinela caiu! A memória no fundo da caverna está livre."

func make_enemy(spawn: Dictionary) -> Dictionary:
	var stats = {"chefe": [480,9,23,140,"Grom, o Guardião das Raízes"], "vespera": [365,8,25,150,"Véspera, a Sineira Afogada"], "arquivista": [430,8,27,185,"Arquivista do Breu"], "miniboss": [120,18,20,80,"Sentinela do Eco"], "mago": [70,10,12,45,"Tecelão de sombras"]}.get(spawn.type, [40,5,8,20,"Errante do Véu"])
	var boss = spawn.type in ["chefe", "vespera", "arquivista"]
	return {"id": spawn.id, "type": spawn.type, "name": stats[4], "hp": stats[0], "max_hp": stats[0], "defense": stats[1], "attack": stats[2], "xp": stats[3], "boss": boss,
		"body": BODY.new(spawn.x, spawn.y, (120 if spawn.type == "chefe" else 76) if boss else (55 if spawn.type == "miniboss" else 32), (160 if spawn.type == "chefe" else 105) if boss else (76 if spawn.type == "miniboss" else 52)),
		"state": "patrol", "time": 0.4, "direction": -1.0, "slow": 0.0, "burn": 0.0, "death": 0.0, "charge": 0.0, "origin": spawn.x, "flash": 0.0, "impulse": 0.0, "target": 0.0, "stun_protection": 0.0, "jump_cooldown": 0.0, "waiting": false, "rewarded": false, "pattern": 0}

func _update_ai(enemy: Dictionary, dt: float):
	enemy.flash = maxf(0, enemy.flash - dt)
	if enemy.hp <= 0: enemy.death += dt; return
	enemy.time -= dt; enemy.slow = maxf(0, enemy.slow - dt); enemy.stun_protection = maxf(0, enemy.stun_protection - dt); enemy.jump_cooldown = maxf(0, enemy.jump_cooldown - dt)
	if enemy.burn > 0:
		var before = enemy.burn; enemy.burn -= dt
		if int(before * 2) != int(maxf(0, enemy.burn) * 2): hit(enemy, enemy.defense + 2, "queimadura")
	if enemy.hp <= 0: return
	if enemy.state == "stunned":
		enemy.body.vx = enemy.impulse; _move_enemy(enemy, dt)
		if enemy.time <= 0: enemy.state = "recover"; enemy.time = 0.12
		return
	if enemy.charge > 0:
		enemy.charge -= dt; enemy.body.vx = enemy.direction * (625 if enemy.type == "vespera" else 460); _move_enemy(enemy, dt)
		if enemy.body.overlap(hero.x, hero.y, hero.w, hero.h): hurt(28, enemy.body.center(), false)
		if enemy.charge <= 0: enemy.state = "recover"; enemy.time = 0.68
		return
	var distance = hero.center() - enemy.body.center()
	var far = absf(distance) > 620
	match enemy.state:
		"prepare":
			enemy.body.vx = 0
			if enemy.time <= 0: enemy.state = "attack"; enemy.time = 0.16; _enemy_attack(enemy)
		"attack":
			enemy.body.vx = 0
			if enemy.time <= 0: enemy.state = "recover"; enemy.time = 1.1 if enemy.boss else 0.68
		"recover":
			enemy.body.vx = 0
			if enemy.time <= 0: enemy.state = "chase"
		_:
			enemy.state = "patrol" if far else "chase"
			if not far and absf(distance) > 8: enemy.direction = 1.0 if distance >= 0 else -1.0
			elif absf(enemy.body.x - enemy.origin) > 115: enemy.direction = -1.0 if enemy.body.x > enemy.origin else 1.0
			var reach = 440 if enemy.boss else (390 if enemy.type in ["arqueiro", "mago", "voador"] else 84)
			var aligned = absf(hero.y - enemy.body.y) < (190 if enemy.boss or reach > 100 else 60)
			if absf(distance) < reach and aligned: enemy.waiting = true
			if absf(distance) > reach + 24 or not aligned: enemy.waiting = false
			var clear = clear_line(enemy.body.center(), enemy.body.y + enemy.body.h / 2, hero.center(), hero.y + 24)
			if enemy.waiting and aligned and clear and ai_reservation <= 0 and enemy.time <= 0:
				enemy.body.vx = 0; enemy.state = "prepare"; enemy.time = (0.61 if hard else 0.8) if enemy.boss else (0.40 if hard else 0.65)
				ai_reservation = 0.32 if hard else 0.65; enemy.pattern += 1; enemy.target = hero.center()
				if enemy.boss: message = enemy.name + (": observe as marcas no chão e pule!" if enemy.pattern % 2 == 0 else ": saia da trajetória do ataque!")
			else:
				var speed = 145 if enemy.type == "veloz" else (75 if enemy.boss else 84)
				if far: speed = 100
				if enemy.slow > 0: speed *= 0.4
				var desired = 0.0 if enemy.waiting and clear else enemy.direction * speed
				var support_x = enemy.body.center() + enemy.direction * 30; var support_y = enemy.body.bottom() + 8
				var supported = false; var wall = false; var front = enemy.body.x + enemy.body.w if enemy.direction > 0 else enemy.body.x - 8
				for b in map_data.blocks:
					if support_x >= b.x and support_x < b.x + b.w and support_y >= b.y and support_y < b.y + b.h: supported = true
					if not b.oneWay and Rect2(b.x,b.y,b.w,b.h).intersects(Rect2(front,enemy.body.y,8,enemy.body.h-3)): wall = true
				var climb = hero.bottom() < enemy.body.bottom() - 35 and absf(distance) < 300
				if enemy.body.grounded and desired != 0 and (wall or not supported or not far and climb):
					var velocity = enemy.direction * 205; var target = enemy.body.center() + enemy.direction * 200 if far else hero.center()
					if enemy.jump_cooldown <= 0 and enemy.body.can_jump(velocity, target, map_data): enemy.body.jump(); enemy.jump_cooldown = 0.6; desired = velocity
					elif wall or not supported:
						desired = 0
						if far: enemy.direction *= -1; enemy.jump_cooldown = 0.6
				if not enemy.body.grounded and enemy.jump_cooldown > 0: desired = enemy.direction * 205
				enemy.body.move(desired, dt)
	_move_enemy(enemy, dt)

func _move_enemy(enemy: Dictionary, dt: float):
	enemy.body.step(dt, map_data.blocks); enemy.body.x = clampf(enemy.body.x, 0, map_data.width - enemy.body.w)
	if enemy.body.y > 660: hit(enemy, enemy.hp + enemy.defense + 1, "queda")

func clear_line(x1: float, y1: float, x2: float, y2: float) -> bool:
	for b in map_data.blocks:
		if b.oneWay: continue
		if _cuts_rect(Vector2(x1,y1), Vector2(x2,y2), Rect2(b.x,b.y,b.w,b.h)): return false
	return true

static func _cuts_rect(a: Vector2, b: Vector2, rect: Rect2) -> bool:
	if rect.has_point(a) or rect.has_point(b): return true
	var p = rect.position; var q = rect.end
	for edge in [[p,Vector2(q.x,p.y)], [Vector2(q.x,p.y),q], [q,Vector2(p.x,q.y)], [Vector2(p.x,q.y),p]]:
		if Geometry2D.segment_intersects_segment(a,b,edge[0],edge[1]) != null: return true
	return false

func _enemy_attack(enemy: Dictionary):
	var phase2 = enemy.hp * 2 < enemy.max_hp; var x = enemy.body.center()
	if enemy.type == "vespera":
		if enemy.pattern % 2 == 0:
			for d in [-1,1]:
				projectiles.append(make_projectile(x,477,d*350,0,30,true,"onda"))
				if phase2: projectiles.append(make_projectile(x,477,d*210,0,27,true,"onda"))
		else: enemy.charge = 0.56 if phase2 else 0.37
	elif enemy.type == "arquivista":
		if enemy.pattern % 2 == 0:
			for offset in range(-2 if phase2 else -1,3 if phase2 else 2): hazards.append({"x": clampf(enemy.target+offset*150,90,map_data.width-90),"width":74,"wait":0.52+abs(offset)*0.16,"life":0.38,"type":"tinta"})
		else:
			for k in (5 if phase2 else 3): projectiles.append(make_projectile(x,enemy.body.bottom()-42,enemy.direction*(285+k*24),-160+k*55,25,true,"sombra"))
	elif enemy.type == "chefe":
		if enemy.pattern % 2 == 0:
			var count = 5 if phase2 else 3
			for k in count: hazards.append({"x":clampf(hero.center()+(k-count/2)*140,150,1370),"width":48,"wait":0.7+k*0.13,"life":0.38,"type":"raiz"})
		else:
			for d in [-1,1]: projectiles.append(make_projectile(x,477,d*(370 if phase2 else 290),0,30,true,"onda"))
			if phase2: projectiles.append(make_projectile(x,400,enemy.direction*300,0,24,true,"espinho"))
			enemy.charge = 0.42 if phase2 else 0.28
	elif enemy.type in ["arqueiro","mago","voador"]:
		if absf(hero.center()-x)>414 or signf(hero.center()-x)!=enemy.direction or not clear_line(x,enemy.body.y+20,hero.center(),hero.y+24): return
		var vector = Vector2(hero.center()-x,hero.y+24-enemy.body.y-20).normalized()*260
		projectiles.append(make_projectile(x,enemy.body.y+20,vector.x,vector.y,enemy.attack+10,true,"sombra" if enemy.type=="mago" else "osso"))
	elif signf(hero.center()-x)==enemy.direction and hero.overlap(x if enemy.direction>0 else x-84,enemy.body.y-8,84,enemy.body.h+16) and clear_line(x,enemy.body.y+24,hero.center(),hero.y+24):
		hurt(enemy.attack+((20 if enemy.type=="miniboss" else 4) if enemy.pattern%3==0 else 0)+9,x,false)

func make_projectile(x: float,y: float,vx: float,vy: float,damage: int,hostile: bool,kind: String) -> Dictionary:
	return {"x":x,"y":y,"vx":vx,"vy":vy,"damage":damage,"hostile":hostile,"element":kind,"life":2.4}

func _update_projectiles(dt: float):
	for p in projectiles:
		if p.life<=0: continue
		var old_x=p.x; var old_y=p.y; p.x+=p.vx*dt; p.y+=p.vy*dt; p.life-=dt
		var x=p.x-9; var y=p.y-9; var height=23 if p.element=="onda" else 18
		var blocked=not clear_line(old_x,old_y,p.x,p.y)
		for b in map_data.blocks:
			if not b.oneWay and Rect2(b.x,b.y,b.w,b.h).intersects(Rect2(x,y,18,height)): blocked=true; break
		if blocked: p.life=0; continue
		if p.hostile and hero.overlap(x,y,18,height): hurt(p.damage,p.x,false); p.life=0
		if not p.hostile:
			for enemy in enemies:
				if enemy.hp>0 and enemy.body.overlap(x,y,18,height):
					hit(enemy,p.damage,p.element); p.life=0
					if p.element=="fogo":
						for other in enemies:
							if other!=enemy and other.hp>0 and absf(other.body.center()-p.x)<110 and clear_line(p.x,p.y,other.body.center(),other.body.y+24): hit(other,p.damage/2,"fogo")
					break
	projectiles=projectiles.filter(func(p): return p.life>0 and p.x>=0 and p.x<=map_data.width)

func hurt(damage: int,origin: float,fall: bool):
	if (invulnerable>0 and not fall) or not alive(): return
	var protects=input.defend and (mage or signf(origin-hero.center())==direction)
	if protects and energy>=15 and not fall: energy-=15; damage=int(damage*0.35); effect(hero.center(),hero.y+25,"DEFESA","gelo")
	var loss=mini(hp,maxi(1,damage-defense)); hp-=loss
	if not mage: resource=mini(100,resource+10)
	invulnerable=0.85; shake=0.14
	if not protects: attack_time=-1; pending=0
	effect(hero.center(),hero.y,"-%d"%loss,"dano"); sound="dano"
	if not input.defend: knockback=0.13; knock_velocity=signf(hero.center()-origin)*150; hero.vy=-140
	if not alive(): deaths+=1; message="O Véu recolheu parte de suas moedas. Enter retorna ao último descanso."

func effect(x: float,y: float,text: String,kind: String,life: float=0.7):
	effects.append({"x":x,"y":y,"text":text,"kind":kind,"life":life,"total":life})

func add_potion():
	if items.size()>=62: coins+=10; return
	items.append({"name":"Poção de vida","description":"Recupera 40 de vida","type":"pocao","value":40})

func use_potion():
	for index in items.size():
		if items[index].type=="pocao": use_item(index); return
	message="Sem poções. Visite Mira."

func use_item(index: int):
	if index<0 or index>=items.size(): return
	var item=items[index]
	if item.type=="arma": equipped=index; message=item.name+" equipada (+%d)."%item.value
	elif hp<max_hp:
		hp=mini(max_hp,hp+int(item.value)); items.remove_at(index)
		if equipped>index: equipped-=1
		effect(hero.center(),hero.y,"+VIDA","cura"); sound="cura"
	else: message="Vida cheia. A poção foi preservada."

func load_map(id: int,x: float,y: float):
	map_data=maps[id]; hero.reposition(x,y); attack_time=-1; dash=0; pending=0; knockback=0; hits.clear()
	enemies.clear(); projectiles.clear(); hazards.clear(); effects.clear()
	for spawn in map_data.enemies:
		if not defeated.has(spawn.id): enemies.append(make_enemy(spawn))

func nearby() -> Dictionary:
	var closest={}; var best=85.0
	for point in map_data.points:
		var distance=absf(point.x-hero.center())
		if distance>=best or absf(point.y-hero.bottom())>=75 or point.id=="irmao" and facts.has("tomas"): continue
		best=distance; closest=point
	return closest

func interact():
	var point=nearby()
	if point.is_empty(): message="Aproxime-se de alguém ou de um objeto e pressione E."; return
	match point.type:
		"saida":
			if map_data.id==4 and not facts.has("grom"): message="A arena está selada. Derrote Grom."; return
			if point.destination==5 and map_data.id==4 and not decided_grom(): message="Examine o primeiro selo para abrir a passagem aos canais."; return
			if point.destination==7 and not facts.has("seloSino"): message="Escute o segundo selo antes de seguir."; return
			var previous=map_data.id; var entry=150.0
			for back in maps[int(point.destination)].points:
				if back.type=="saida" and back.destination==previous: entry=back.x+(-115 if point.destination<previous else 100); break
			load_map(point.destination,maxf(35,entry),440)
			if point.destination==4 and not facts.has("grom"): dialog="entradaGrom"; message="GROM: Vocês quebraram o juramento. Agora as raízes cobrarão a dívida."
			if point.destination==6 and not defeated.has("vespera"): dialog="entradaVespera"; message="Véspera: quando ouvir o sino, conte os nomes dos vivos. Não deixe que contem por você."
			save()
		"descanso":
			for enemy in enemies:
				if enemy.hp>0 and absf(enemy.body.x-hero.x)<350: message="Inimigos próximos. Afaste-os para descansar."; return
			checkpoint=map_data.id; checkpoint_x=point.x-15; checkpoint_y=point.y-54; hp=max_hp
			if mage: resource=60
			energy=100; message="Descanso: vida e recursos restaurados. Progresso salvo."; save()
		"inscricao":
			dialog="inscricao"; message="O repique varre as pedras. Quando a lança baixar, o ataque cruza o salão. A inscrição termina com o nome Véspera." if point.id=="placaSino" else "Registro de Malachar: todas as noites retiro um nome do livro. À décima terceira noite, nem a morte saberá a quem procurar."
		"coleta","bau","runa","reliquia","atalho","selo","seloMaior": _collect(point)
		_:
			dialog=point.id
			match point.id:
				"lia": message="Lia: onde o sino toca, alguém esquece um nome." if decided_grom() else "Lia: o sino tocou treze vezes e meu irmão ainda não voltou da caverna. Você pode trazer Tomas de volta?"
				"irmao": message="Tomas: a Sentinela guarda a noite em que Grom entregou a chave. Quem a recebeu tinha uma marca na mão, igual à sua."
				"ferreiro": message="Borin: já forjei para os guardiões. Posso temperar sua arma ou contar o que ouvi no santuário."
				_: message="Mira: traga duas ervas lunares ou pergunte o que se ouve perto dos selos."

func _collect(point: Dictionary):
	if facts.has(point.id):
		if point.type=="atalho": load_map(0,2100,440); message="A ponte antiga levou você de volta a Eldoria."; save()
		elif point.type=="selo" and not decided_grom(): dialog="final"; message="Restaurar o primeiro selo ou libertar a memória de Grom?"
		else: message="Você já recolheu esta descoberta."
		return
	if point.id=="reliquia" and not defeated.has("sentinela"): message="A Sentinela do Eco protege a memória."; return
	if point.type=="selo" and not facts.has("grom"): message="Derrote o guardião para alcançar o selo."; return
	if point.id=="seloSino" and not defeated.has("vespera"): message="Véspera guarda o segundo selo."; return
	if point.id=="seloArquivo":
		if not defeated.has("arquivista"): message="O Arquivista protege o registro dos nomes."; return
		dialog="desfecho"; message="O livro guarda os nomes roubados. Confie-os às famílias de Eldoria ou devolva-os ao Véu para que cada espírito encontre o caminho."; return
	facts[point.id]=true; message="Encontrado: "+point.name+". Consulte o diário (O)."
	match point.type:
		"bau":
			if point.id=="bau2": equip_new("Cajado do Eco" if mage else "Lâmina do Eco",12)
			else: coins+=25; add_potion()
		"selo": dialog="final"; message="Grom se lembra da sua mão na pedra. Você ajudou a fechar o Véu. Vai restaurar o selo ou libertar a memória dele?"
		"seloMaior": dialog="memoriaSino"; message="Véspera repete os nomes das famílias. Na lembrança, vê Malachar raspar o próprio nome e o Arquivista fechar o livro antes que outras páginas se apaguem."
		"reliquia": dialog="memoriaCaverna"; message="Na lembrança, você grava o juramento na pedra. Grom entrega a chave à mesma mão que segura o cinzel." if mage else "Na lembrança, você molda o fecho na forja de Borin. A fuligem se desfaz e revela a marca na sua mão."
		"atalho": message="Atalho desbloqueado: E na ponte retorna a Eldoria."
	save()

func equip_new(item_name: String,bonus: int):
	for index in items.size():
		if items[index].type=="arma" and items[index].name==item_name: equipped=index; return
	items.append({"name":item_name,"description":"Arma da jornada","type":"arma","value":bonus}); equipped=items.size()-1

func options() -> Array:
	match dialog:
		"lia": return ["Aceitar: procurar Tomas","Entregar resgate / receber recompensa","Voltar"]
		"mercador": return ["Comprar poção (15 moedas)","Curar (10 moedas)","Entregar duas ervas (+35 moedas)","Pedir uma dica","Ouvir a história das fitas"]
		"ferreiro": return ["Forjar arma (+9 ataque / 40 moedas)","Pedir uma dica","Ouvir a história do primeiro fecho"]
		"final": return ["Restaurar o selo","Libertar a memória de Grom"]
		"desfecho": return ["Entregar os nomes a Eldoria","Devolver os nomes ao Véu"]
		_: return ["Continuar"]

func choose(option: int):
	if dialog.is_empty() or option<1 or option>options().size(): return
	match dialog:
		"lia":
			if option==1: facts.missaoTomas=true
			if option==2 and facts.has("tomas") and not facts.has("resgateEntregue"): facts.resgateEntregue=true; coins+=45; reward(30); add_potion(); message="Missão concluída: Tomas voltou. +45 moedas, +30 XP, poção."
		"irmao": facts.tomas=true; message="Tomas retornará a Eldoria. Fale com Lia para receber a recompensa."
		"ferreiro":
			if option==2: dialog="conversa"; message="Borin: quando Véspera ergue o sino, as pedras tremem. Procure as passarelas acima da água." if decided_grom() else "Borin: guarda erguida protege a frente. Quando Grom baixar o corpo, salte sobre a onda. Use o intervalo para atacar."; return
			if option==3: dialog="conversa"; message="Borin: o primeiro fecho tem meu brasão. Quantos nomes ficaram do outro lado?"; return
			if option==1 and coins>=40 and not facts.has("forja") and weapon_bonus()<9:
				coins-=40; facts.forja=true; equip_new("Cajado temperado" if mage else "Espada temperada",9); message="Arma forjada e equipada."
			else: message="Forja exige 40 moedas e arma inferior a +9; uma vez por jornada."
		"mercador":
			if option>=4: dialog="conversa"; message="Mira: encontrei uma fita com minha letra e um nome que não reconhecia." if option==5 else ("Mira: quando o Arquivista marcar seus pés com tinta, saia do lugar. Descanse na última lanterna." if facts.has("seloSino") else "Mira: procure ervas nas plataformas altas. Descanse no altar antes de enfrentar Grom."); return
			if option==1 and coins>=15 and items.size()<62: coins-=15; add_potion(); message="Poção comprada."
			elif option==2 and coins>=10: coins-=10; hp=max_hp; message="Vida restaurada."
			elif option==3 and facts.has("erva1") and facts.has("erva2") and not facts.has("ervasEntregues"): facts.ervasEntregues=true; coins+=35; reward(25); add_potion(); message="Ervas entregues. +35 moedas, +25 XP e poção."
			else: message="Faltam moedas ou ervas; recompensas não podem ser repetidas."
		"final": facts["restaurou" if option==1 else "libertou"]=true; dialog="fimRaizes"; message="O selo se fecha e Grom perde a voz. Um sino chama pelos vivos." if option==1 else "As raízes florescem. Grom recupera a voz e abre a passagem para os canais de Véspera."; save(); return
		"desfecho": facts["nomesVivos" if option==1 else "nomesVeu"]=true; victory=true; message=ending()
	dialog=""; clear_input(); save()

func ending() -> String:
	return ("Lia abre o livro na praça. As famílias voltam a pronunciar os nomes perdidos." if facts.has("nomesVivos") else "Ao amanhecer, o livro se esvazia. Atrás do Véu, cada espírito ouve seu nome uma última vez.")+(" Raízes novas crescem ao redor das lanternas de Mira." if facts.has("libertou") else " O primeiro selo repousa em silêncio.")

func objective() -> String:
	if victory: return "Registro dos nomes recuperado"
	if facts.has("seloSino"): return "Examine o terceiro selo" if defeated.has("arquivista") else "Encontre o Arquivista"
	if decided_grom(): return "Escute o segundo selo" if defeated.has("vespera") else "Siga ao Campanário"
	return "Examine o primeiro selo" if facts.has("grom") else "Encontre o primeiro guardião"

func journal() -> Array:
	return ["I. Santuário de Grom: "+("concluído" if decided_grom() else "examine o primeiro selo após o duelo"),"II. Campanário: "+("concluído" if facts.has("seloSino") else "siga pelos canais e escute o segundo selo"),"III. Arquivo: "+("concluído" if victory else "recupere o registro dos nomes"),"Memória da caverna: "+("recuperada" if facts.has("reliquia") else "pendente"),"Tomas: "+("resgate entregue" if facts.has("resgateEntregue") else ("retorne a Lia" if facts.has("tomas") else "fale com Lia e visite a caverna")),"Ervas lunares: %d + %d"%[int(facts.has("erva1")),int(facts.has("erva2"))],"Arma secreta da caverna: "+("encontrada" if facts.has("bau2") else "oculta nas plataformas altas")]

func respawn():
	if alive(): return
	coins=int(coins*0.85); hp=max_hp
	if mage: resource=60
	energy=100; load_map(checkpoint,checkpoint_x,checkpoint_y); invulnerable=2
	message="Você retorna ao último descanso. Perdeu 15% das moedas."; save()

func save():
	if save_requested.is_valid(): save_requested.call()

func export_data() -> Dictionary:
	return {"version":1,"heroClass":"MAGO" if mage else "GUERREIRO","heroName":hero_name,"xp":xp,"hp":hp,"resource":resource,"map":map_data.id,"x":hero.x,"y":hero.y,"checkpoint":checkpoint,"cx":checkpoint_x,"cy":checkpoint_y,"coins":coins,"deaths":deaths,"hard":hard,"equipped":equipped,"facts":facts.keys(),"defeated":defeated.keys(),"items":items.duplicate(true)}
