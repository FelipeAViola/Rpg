extends SceneTree
var failures=[]
var checked=0
func _initialize(): call_deferred("run")
func buttons(node: Node) -> Array:
	var result=[]
	if node is Button and node.visible: result.append(node)
	for child in node.get_children(): result.append_array(buttons(child))
	return result
func layout(scene,label: String):
	await process_frame; await process_frame; await process_frame
	for button in buttons(scene.interface):
		checked+=1
		var rect=button.get_global_rect()
		if rect.position.y<0 or rect.end.y>720 or rect.position.x<0 or rect.end.x>1280:
			failures.append(label+" / "+button.text+" / "+str(rect))
func run():
	var scene=load("res://scenes/main.tscn").instantiate(); root.add_child(scene); scene.test_mode=true
	await layout(scene,"menu")
	scene.screen="create"; scene._show_interface(); await layout(scene,"criação")
	scene._start_journey(); scene.game.save_requested=func(): pass
	await layout(scene,"prólogo")
	for n in 3: scene._next_intro()
	for panel in ["pause","inventory","journal","map"]:
		scene.panel=panel; scene._show_interface(); await layout(scene,panel)
	scene.panel=""; scene.game.dialog="mercador"; scene._show_interface(); await layout(scene,"mercador")
	scene.game.dialog=""; scene.game.hp=0; scene._show_interface(); await layout(scene,"morte")
	scene.game.hp=120; scene.game.victory=true; scene.game.facts.nomesVivos=true; scene._show_interface(); await layout(scene,"final")
	# Exercita os sinais dos botões, além da montagem das telas.
	scene.screen="create"; scene.classic_mode=false; scene._show_interface(); await process_frame
	for button in buttons(scene.interface):
		if button.text.begins_with("Mago"): button.pressed.emit(); break
	await process_frame
	if not scene.selected_mage: failures.append("botão Mago não selecionou classe")
	scene.classic_mode=true; scene._start_journey(); await layout(scene,"clássico exploração")
	scene.classic.advance_room(); scene._show_interface(); await layout(scene,"clássico combate")
	for button in buttons(scene.interface):
		if button.text=="Atacar": button.pressed.emit(); break
	await process_frame
	if scene.classic.enemy.hp!=23: failures.append("botão Atacar não executou ação esperada")
	for kind in ["espada","magia","impacto","dano","cura","dash"]: scene._play_sound(kind)
	await process_frame
	if scene.sound_cache.size()!=6: failures.append("efeitos sonoros incompletos")
	print("LAYOUT: %d botões conferidos; %d falhas."%[checked,failures.size()])
	for failure in failures: print("FALHA: "+failure)
	scene.speaker.stop(); scene.speaker.stream=null
	await create_timer(0.25).timeout
	scene.queue_free(); await process_frame
	await create_timer(0.10).timeout
	quit(0 if failures.is_empty() else 1)
