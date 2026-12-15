extends SceneTree
const CAMPAIGN=preload("res://scripts/campaign.gd")
const BODY=preload("res://scripts/body.gd")
const STORE=preload("res://scripts/save_store.gd")
const CLASSIC=preload("res://scripts/classic.gd")
var passed=0
var failures=[]
var temp_path=""

func _initialize():
	call_deferred("run")

func check(condition: bool,label: String):
	if condition: passed+=1
	else: failures.append(label); push_error("FALHOU: "+label)

func frames(game,seconds: float,hz: float=120):
	for i in int(round(seconds*hz)): game.advance(1.0/hz)

func at_point(game,id: String):
	for point in game.map_data.points:
		if point.id==id: game.hero.reposition(point.x-15,point.y-54); return
	push_error("Ponto ausente: "+id)

func isolated(mage: bool=false):
	var game=CAMPAIGN.new(mage,"Teste"); game.intro=false; game.load_map(1,150,446)
	game.map_data=game.map_data.duplicate(true); game.map_data.blocks=[{"x":0,"y":500,"w":3900,"h":150,"oneWay":false}]
	game.enemies.clear(); return game

func enemy(game,id="osso1",kind="soldado",x=220.0):
	var item=game.make_enemy({"id":id,"type":kind,"x":x,"y":448})
	game.enemies.append(item); return item

func run():
	var game=CAMPAIGN.new()
	check(game.maps.size()==8,"oito mapas")
	var blocks=0; var points=0; var enemies=0
	for map in game.maps:
		blocks+=map.blocks.size(); points+=map.points.size(); enemies+=map.enemies.size()
	check(blocks==44 and points==35 and enemies==18,"geometria e encontros completos")
	for map in game.maps:
		check(map.id>=0 and map.id<8 and map.width>1280,"mapa válido %d"%map.id)
		for point in map.points:
			if point.type=="saida": check(point.destination>=0 and point.destination<8,"destino "+point.id)
	var body=BODY.new(150,400)
	for i in 240: body.step(1.0/120,game.maps[0].blocks)
	check(body.grounded and is_equal_approx(body.bottom(),500),"pouso no chão")
	body.jump(); body.step(1.0/120,game.maps[0].blocks); check(body.vy<0,"salto")
	var before=body.vy; body.release_jump(); check(body.vy>before,"soltar salto reduz altura")
	var platform=[{"x":0,"y":300,"w":500,"h":16,"oneWay":true}]
	body=BODY.new(100,240)
	for i in 100: body.step(1.0/120,platform)
	check(body.grounded and is_equal_approx(body.bottom(),300),"plataforma atravessável")
	body.drop()
	for i in 40: body.step(1.0/120,platform)
	check(body.y>300,"descer plataforma")
	body=BODY.new(100,446); body.grounded=true
	var wall=[{"x":0,"y":500,"w":600,"h":200,"oneWay":false},{"x":180,"y":350,"w":50,"h":150,"oneWay":false}]
	for i in 120: body.move(720,1.0/120); body.step(1.0/120,wall)
	check(body.x+body.w<=180.01,"parede bloqueia dash")
	var positions=[]
	for hz in [30,60,144]:
		var replay=isolated(); replay.input.right=true; frames(replay,1.0,hz); positions.append(replay.hero.x)
	check(absf(positions[0]-positions[1])<0.01 and absf(positions[1]-positions[2])<0.01,"simulação equivalente 30/60/144 Hz")
	for mage in [false,true]:
		var hero=isolated(mage)
		check(hero.hp==(100 if mage else 120),"vida base "+str(mage))
		check(hero.weapon_bonus()==4,"arma inicial")
		hero.hp-=20; var count=hero.items.size(); hero.use_potion()
		check(hero.hp==hero.max_hp and hero.items.size()==count-1,"poção cura e consome")
		hero.use_potion(); check(hero.items.size()==count-1,"poção preservada com vida cheia")
		hero.equip_new("Teste",9); hero.equip_new("Teste",9)
		check(hero.weapon_bonus()==9 and hero.items.size()==count,"equipar não duplica arma")
		hero.reward(130); check(hero.level==4 and hero.max_hp==(160 if mage else 180),"níveis até quatro")
		var data=hero.export_data(); check(STORE.validate(data).is_empty(),"save válido")
		var restored=STORE.restore(data)
		check(restored!=null and restored.hp==hero.hp and restored.weapon_bonus()==9,"restaurar classe e itens")
		data.map=7; check(not STORE.validate(data).is_empty(),"rejeitar avanço sem selos")
		data=hero.export_data(); data.x="invalid"; check(not STORE.validate(data).is_empty(),"rejeitar coordenada inválida")
	var knight=isolated(); var target=enemy(knight)
	knight.input.light=true; frames(knight,0.32)
	check(target.hp==13,"leve do guerreiro causa 27 uma vez")
	frames(knight,0.3); check(target.hp==13,"golpe não repete sem pressionamento")
	knight.input.light=true; frames(knight,0.5); check(target.hp==0 and knight.xp==20,"segundo golpe derrota e premia")
	var previous_xp=knight.xp; knight.hit(target,999,"fisico"); check(knight.xp==previous_xp,"recompensa não repete")
	var shield=isolated(); var protected=enemy(shield,"osso3","escudo")
	shield.hit(protected,32,"fisico"); check(protected.hp==31,"escudo protege frente")
	protected.direction=1; shield.hit(protected,32,"fisico"); check(protected.hp==4,"escudo não protege retaguarda")
	var combo=isolated(); combo.start_attack(false,false,false); combo.attack_time=-1; combo.start_attack(false,false,false); combo.attack_time=-1; combo.start_attack(false,false,false)
	check(combo.combo==3 and combo.attack_damage==41,"terceiro combo aumenta dano")
	var heavy=isolated(); heavy.start_attack(false,false,true); check(heavy.attack_damage==56 and is_equal_approx(heavy.preparation(),0.30),"forte e preparação")
	var mage=isolated(true); var victim=enemy(mage)
	mage.input.light=true; frames(mage,0.42)
	check(victim.hp==19 and mage.resource==60,"arcano básico acerta sem custo de mana")
	mage=isolated(true); mage.start_attack(true,true,false); check(mage.resource==30 and mage.element()=="gelo","gelo custa 30 mana")
	mage.attack_time=-1; mage.start_attack(true,false,false); check(mage.resource==0 and mage.element()=="fogo","fogo custa 30 mana")
	mage.attack_time=-1; mage.start_attack(true,false,false); check(mage.attack_time<0 and mage.resource==0,"especial recusado sem mana")
	mage.input.meditate=true; frames(mage,0.01); check(mage.resource==30,"meditação recupera mana")
	mage.input.meditate=true; frames(mage,0.01); check(mage.resource==30,"recarga da meditação")
	var burning=isolated(true); var burnt=enemy(burning); burnt.hp=200; burnt.max_hp=200
	burning.hit(burnt,30,"fogo"); var life=burnt.hp; frames(burning,1.0)
	check(burnt.hp<life,"queimadura causa dano periódico")
	var freeze=isolated(true); var frozen=enemy(freeze); freeze.hit(frozen,10,"gelo"); check(frozen.slow==3,"gelo aplica lentidão")
	frames(freeze,3.3); check(frozen.slow<=0,"lentidão termina")
	var guarding=isolated(); guarding.input.defend=true; guarding.hurt(40,guarding.hero.center()+50,false)
	check(guarding.hp==116 and guarding.energy==85,"defesa reduz dano e gasta energia")
	var hp=guarding.hp; guarding.hurt(40,guarding.hero.center()+50,false); check(guarding.hp==hp,"invulnerabilidade de dano")
	var ai=isolated(); var mob=enemy(ai); frames(ai,0.5); check(mob.state=="prepare","inimigo anuncia ataque")
	var walking=isolated(); walking.input.right=true; frames(walking,0.1); walking.clear_input(); check(walking.hero.vx==0 and not walking.input.right,"pausa limpa entrada")
	# Missões e travessia do roteiro; posicionamento determinístico testa regras, não percurso humano.
	for ending in [1,2]:
		var campaign=CAMPAIGN.new(ending==2,"Campanha"); campaign.intro=false
		at_point(campaign,"lia"); campaign.interact(); campaign.choose(1)
		check(campaign.facts.has("missaoTomas"),"aceitar missão Tomas")
		campaign.load_map(2,605,446); campaign.interact(); campaign.choose(1)
		check(campaign.facts.has("tomas"),"resgatar Tomas")
		campaign.load_map(0,285,446); campaign.interact(); campaign.choose(2)
		var coins=campaign.coins; campaign.dialog="lia"; campaign.choose(2)
		check(campaign.facts.has("resgateEntregue") and campaign.coins==coins,"entrega única de resgate")
		campaign.load_map(1,1025,261); campaign.interact(); check(campaign.facts.has("erva1"),"primeira erva")
		campaign.load_map(2,835,246); campaign.interact(); check(campaign.facts.has("erva2"),"segunda erva")
		campaign.load_map(0,1105,446); campaign.interact(); campaign.choose(3); check(campaign.facts.has("ervasEntregues"),"entregar ervas")
		campaign.load_map(2,2485,446); campaign.interact(); check(not campaign.facts.has("reliquia"),"memória bloqueada pelo miniboss")
		var sentinels=campaign.enemies.filter(func(e): return e.id=="sentinela")
		campaign.hit(sentinels[0],9999,"fisico"); campaign.interact(); campaign.choose(1)
		check(campaign.facts.has("reliquia"),"memória liberada")
		campaign.load_map(3,2445,446); campaign.interact(); campaign.choose(1)
		check(campaign.map_data.id==4,"acesso a Grom")
		at_point(campaign,"canais"); campaign.interact(); check(campaign.map_data.id==4,"canais bloqueados pelo chefe")
		var bosses=campaign.enemies.filter(func(e): return e.id=="grom"); campaign.hit(bosses[0],9999,"fisico")
		at_point(campaign,"selo"); campaign.interact(); campaign.choose(ending); campaign.choose(1)
		check(campaign.decided_grom(),"escolha primeiro selo")
		at_point(campaign,"canais"); campaign.interact(); check(campaign.map_data.id==5,"passagem aos canais")
		at_point(campaign,"campanario"); campaign.interact(); campaign.choose(1); check(campaign.map_data.id==6,"passagem ao campanário")
		at_point(campaign,"arquivo"); campaign.interact(); check(campaign.map_data.id==6,"arquivo bloqueado pelo sino")
		bosses=campaign.enemies.filter(func(e): return e.id=="vespera"); campaign.hit(bosses[0],9999,"fisico")
		at_point(campaign,"seloSino"); campaign.interact(); campaign.choose(1); check(campaign.facts.has("seloSino"),"segundo selo")
		at_point(campaign,"arquivo"); campaign.interact(); check(campaign.map_data.id==7,"passagem ao arquivo")
		bosses=campaign.enemies.filter(func(e): return e.id=="arquivista"); campaign.hit(bosses[0],9999,"fisico")
		at_point(campaign,"seloArquivo"); campaign.interact(); campaign.choose(ending)
		check(campaign.victory and campaign.facts.has("nomesVivos" if ending==1 else "nomesVeu"),"final %d"%ending)
		check(STORE.validate(campaign.export_data()).is_empty(),"save da campanha completa %d"%ending)
		var restored=STORE.restore(campaign.export_data()); check(restored!=null and restored.victory,"restaurar final %d"%ending)
	var bosses=isolated(); bosses.load_map(4,150,446); var boss=bosses.enemies[0]; boss.pattern=2; bosses._enemy_attack(boss)
	check(bosses.hazards.size()==3,"raízes fase um")
	bosses.hazards.clear(); boss.hp=200; bosses._enemy_attack(boss); check(bosses.hazards.size()==5,"raízes fase dois")
	bosses.load_map(6,150,446); boss=bosses.enemies[0]; boss.pattern=2; bosses._enemy_attack(boss); check(bosses.projectiles.size()==2,"Véspera fase um")
	bosses.projectiles.clear(); boss.hp=100; bosses._enemy_attack(boss); check(bosses.projectiles.size()==4,"Véspera fase dois")
	bosses.load_map(7,150,446); boss=bosses.enemies[-1]; boss.pattern=1; bosses._enemy_attack(boss); check(bosses.projectiles.size()==3,"Arquivista fase um")
	bosses.projectiles.clear(); boss.hp=100; bosses._enemy_attack(boss); check(bosses.projectiles.size()==5,"Arquivista fase dois")
	var dead=isolated(true); dead.hp=0; dead.coins=100; dead.facts.missaoTomas=true; dead.respawn()
	check(dead.hp==100 and dead.resource==60 and dead.coins==85 and dead.facts.has("missaoTomas"),"checkpoint preserva progresso e cobra moedas")
	# Save usa caminho temporário, sem tocar no progresso principal do jogador.
	temp_path="user://validacao_"+str(Time.get_ticks_usec())+".json"
	var sample=CAMPAIGN.new(); sample.intro=false
	check(STORE.write_data(sample.export_data(),temp_path).is_empty(),"gravar save temporário")
	var read=STORE.read_data(temp_path); check(read.ok and read.data.heroName==sample.hero_name,"ler save temporário")
	sample.coins=77; check(STORE.write_data(sample.export_data(),temp_path).is_empty(),"atualizar save")
	check(STORE.read_data(temp_path+".bak").data.coins==35,"backup válido preservado")
	var corrupt=FileAccess.open(temp_path,FileAccess.WRITE); corrupt.store_string("inválido"); corrupt.close()
	check(not STORE.read_data(temp_path).ok,"save corrompido rejeitado")
	check(STORE.write_data(sample.export_data(),temp_path).is_empty() and STORE.read_data(temp_path+".bak").data.coins==35,"corrompido não substitui backup válido")
	var java_path=temp_path+".properties"; var java=FileAccess.open(java_path,FileAccess.WRITE)
	java.store_string("versao=1\nclasse=MAGO\nnome=Her\\u00f3i\nxp=0\nvida=100\nrecurso=60\nmapa=0\nx=150.0\ny=440.0\ncheckpoint=0\ncx=1550.0\ncy=440.0\nmoedas=35\nmortes=0\ndificil=false\nfatos=\nderrotados=\nitens=1\nequipada=0\nitem.0.nome=Cajado\nitem.0.descricao=Inicial\nitem.0.tipo=arma\nitem.0.valor=4\n"); java.close()
	var imported=STORE.read_java(java_path); check(imported.ok and imported.data.heroName=="Herói","importar properties Java com Unicode")
	var bad=sample.export_data(); bad.equipped=1; check(not STORE.validate(bad).is_empty(),"poção não pode ser equipada")
	for suffix in ["",".bak",".old",".tmp",".properties"]:
		if FileAccess.file_exists(temp_path+suffix): DirAccess.remove_absolute(ProjectSettings.globalize_path(temp_path+suffix))
	for is_mage in [false,true]:
		var turn=CLASSIC.new(is_mage,"Clássico"); turn.rng.seed=12345; turn.advance_room()
		check(turn.room==1 and turn.state=="battle","clássico inicia combate")
		var before_hp=turn.hp; turn.act("light"); check(turn.enemy.hp==(23 if is_mage else 17),"clássico dano básico")
		check(turn.hp<=before_hp,"clássico contra-ataque")
		turn.hp=1; turn.act("blood"); check(turn.hp==1,"golpe de sangue exige vida")
	# Integração com a cena, construção de menus e painéis nativos.
	var scene=load("res://scenes/main.tscn").instantiate(); root.add_child(scene); scene.test_mode=true
	await process_frame; await process_frame
	check(scene.screen=="menu" and scene.interface.get_child_count()>0,"cena abre menu nativo")
	for is_mage in [false,true]:
		scene.selected_mage=is_mage; scene.classic_mode=false; scene._start_journey(); scene.game.save_requested=func(): pass
		for n in 3: scene._next_intro()
		check(not scene.game.intro,"prólogo completo")
		for index in 8:
			scene.game.load_map(index,150,446); scene.last_map=-1
			await process_frame; await process_frame
			check(scene.game.map_data.id==index,"cena ativa mapa %d"%index)
		for value in ["pause","inventory","journal","map"]:
			scene.panel=value; scene._show_interface(); await process_frame; check(scene.interface.get_child_count()>0,"painel "+value)
		scene.panel=""; scene.game.dialog="mercador"; scene._show_interface(); await process_frame
		check(scene.interface.get_child_count()>0,"diálogo nativo")
		scene.game.dialog=""; scene.game.hp=0; scene._show_interface(); await process_frame; check(scene.interface.get_child_count()>0,"tela de morte")
		scene.game.hp=scene.game.max_hp; scene.game.victory=true; scene.game.facts.nomesVivos=true; scene._show_interface(); await process_frame
		check(scene.interface.get_child_count()>0,"tela de final")
		scene._to_menu(); scene.classic_mode=true; scene._start_journey(); await process_frame
		check(scene.screen=="classic","cena do modo clássico")
	scene.queue_free(); await process_frame
	print("RESULTADO: %d verificações aprovadas; %d falhas."%[passed,failures.size()])
	for failure in failures: print("FALHA: "+failure)
	quit(0 if failures.is_empty() else 1)
