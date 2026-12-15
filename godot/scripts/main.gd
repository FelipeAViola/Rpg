extends Node2D
## Entrada do projeto Godot. Interface em Controls nativos; cenário desenhado pelo Node2D.
const CAMPAIGN=preload("res://scripts/campaign.gd")
const STORE=preload("res://scripts/save_store.gd")
const CLASSIC=preload("res://scripts/classic.gd")
var game
var classic
var screen="menu"
var panel=""
var player_name="Herói"
var selected_mage=false
var difficult=false
var classic_mode=false
var clock=0.0
var camera_x=0.0
var last_map=-1
var armed=true
var intro_page=0
var overlay_key=""
var textures={}
var atlases=[]
var interface: Control
var selector: FileDialog
var confirmation: ConfirmationDialog
var pending_import={}
var notice=""
var effects_enabled=true
var volume=0.25
var speaker: AudioStreamPlayer
var sound_cache={}
var font: Font
var test_mode=false
const GOLD=Color("d5b676")
const INK=Color("111c28")
const TEXT=Color("eee7d6")
const PROLOGUE=[
	"Quando alguém morria em Eldoria, a família acendia uma lanterna e dizia seu nome. Do outro lado do Véu, era assim que os mortos encontravam o caminho de casa.",
	"Treze guardiões fecharam as passagens durante a guerra. Os nomes foram confiados a um livro. Malachar descobriu que apagar um nome apagava sua lembrança entre os vivos.",
	"Você acorda com cinzas nas mãos e a marca de um fecho na pele. Os sinos tocaram treze vezes. Encontre Lia na Vila de Eldoria e descubra sua parte no juramento."
]

func _ready():
	font=ThemeDB.fallback_font
	atlases=JSON.parse_string(FileAccess.get_file_as_string("res://data/atlases.json")).atlases
	_build_inputs()
	var layer=CanvasLayer.new(); layer.name="Interface"; add_child(layer)
	interface=Control.new(); interface.name="MenusPorCodigo"; interface.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT); interface.mouse_filter=Control.MOUSE_FILTER_IGNORE; layer.add_child(interface)
	var theme=Theme.new(); theme.default_font_size=18
	var normal=StyleBoxFlat.new(); normal.bg_color=Color("213544"); normal.border_color=Color("85704d"); normal.set_border_width_all(1); normal.set_corner_radius_all(5); normal.content_margin_top=11; normal.content_margin_bottom=11
	var hover=normal.duplicate(); hover.bg_color=Color("3c5360"); hover.border_color=GOLD
	var focused=normal.duplicate(); focused.set_border_width_all(2); focused.border_color=GOLD
	theme.set_stylebox("normal","Button",normal); theme.set_stylebox("hover","Button",hover); theme.set_stylebox("pressed","Button",hover); theme.set_stylebox("focus","Button",focused)
	theme.set_color("font_color","Button",TEXT); theme.set_color("font_hover_color","Button",Color.WHITE); theme.set_color("font_color","Label",TEXT)
	interface.theme=theme
	speaker=AudioStreamPlayer.new(); speaker.name="EfeitosSonoros"; add_child(speaker)
	selector=FileDialog.new(); selector.access=FileDialog.ACCESS_FILESYSTEM; selector.file_mode=FileDialog.FILE_MODE_OPEN_FILE; selector.filters=PackedStringArray(["*.properties ; Progresso Java"]); selector.title="Selecione ecos-do-veu.properties"; selector.use_native_dialog=true; add_child(selector); selector.file_selected.connect(_import_java)
	confirmation=ConfirmationDialog.new(); confirmation.title="Substituir progresso Godot?"; confirmation.dialog_text="O save Java foi validado. Substituir o progresso Godot? O arquivo Java permanece intacto; o último save Godot válido terá backup."; confirmation.confirmed.connect(_commit_import); add_child(confirmation)
	_show_interface()

func _build_inputs():
	var keys={"left":[KEY_A,KEY_LEFT],"right":[KEY_D,KEY_RIGHT],"down":[KEY_S,KEY_DOWN],"jump":[KEY_SPACE],"run":[KEY_SHIFT],"dash":[KEY_SHIFT],"light":[KEY_J],"heavy":[KEY_F],"special":[KEY_K],"ice":[KEY_U],"defend":[KEY_L],"interact":[KEY_E],"potion":[KEY_H],"meditate":[KEY_R],"inventory":[KEY_I],"journal":[KEY_O],"map":[KEY_M],"pause":[KEY_ESCAPE],"save":[KEY_F5]}
	for action in keys:
		var id="ecos_"+action
		if not InputMap.has_action(id): InputMap.add_action(id,0.25)
		for code in keys[action]:
			var event=InputEventKey.new(); event.physical_keycode=code; InputMap.action_add_event(id,event)
	var buttons={"jump":JOY_BUTTON_A,"dash":JOY_BUTTON_B,"run":JOY_BUTTON_B,"light":JOY_BUTTON_X,"interact":JOY_BUTTON_Y,"special":JOY_BUTTON_RIGHT_SHOULDER,"inventory":JOY_BUTTON_LEFT_SHOULDER,"pause":JOY_BUTTON_START,"map":JOY_BUTTON_BACK,"potion":JOY_BUTTON_LEFT_STICK,"meditate":JOY_BUTTON_RIGHT_STICK}
	for action in buttons:
		var event=InputEventJoypadButton.new(); event.button_index=buttons[action]; event.device=-1; InputMap.action_add_event("ecos_"+action,event)
	for spec in [["left",JOY_AXIS_LEFT_X,-1],["right",JOY_AXIS_LEFT_X,1],["down",JOY_AXIS_LEFT_Y,1],["defend",JOY_AXIS_TRIGGER_LEFT,1],["pad_power",JOY_AXIS_TRIGGER_RIGHT,1]]:
		var id="ecos_"+spec[0]
		if not InputMap.has_action(id): InputMap.add_action(id,0.25)
		var event=InputEventJoypadMotion.new(); event.axis=spec[1]; event.axis_value=spec[2]; event.device=-1; InputMap.action_add_event(id,event)
	for spec in [["left",JOY_BUTTON_DPAD_LEFT],["right",JOY_BUTTON_DPAD_RIGHT],["down",JOY_BUTTON_DPAD_DOWN]]:
		var event=InputEventJoypadButton.new(); event.button_index=spec[1]; event.device=-1; InputMap.action_add_event("ecos_"+spec[0],event)

func _process(dt: float):
	clock+=dt
	if screen=="action" and game!=null:
		var desired=clampf(game.hero.center()-410,0,maxf(0,game.map_data.width-1280))
		if last_map!=game.map_data.id: camera_x=desired; last_map=game.map_data.id
		else: camera_x=lerpf(camera_x,desired,1-exp(-8*dt))
		_sync_overlay()
	queue_redraw()

func _physics_process(dt: float):
	if screen!="action" or game==null or not panel.is_empty() or game.intro or not game.dialog.is_empty() or game.victory or not game.alive(): return
	if not armed:
		if _released_controls(): armed=true
		return
	for key in ["left","right","down","run","defend"]: game.input[key]=Input.is_action_pressed("ecos_"+key)
	for key in game.EVENTS:
		if key=="release_jump": game.input[key]=Input.is_action_just_released("ecos_jump")
		else: game.input[key]=Input.is_action_just_pressed("ecos_"+key)
	if Input.is_action_just_pressed("ecos_pad_power"): game.input["ice" if game.mage else "heavy"]=true
	if not game.mage: game.input.ice=false
	game.advance(dt)
	if not game.sound.is_empty():
		if not test_mode: _play_sound(game.sound)
		game.sound=""

func _unhandled_input(event: InputEvent):
	if event is InputEventKey and event.pressed and not event.echo and event.keycode==KEY_F11:
		DisplayServer.window_set_mode(DisplayServer.WINDOW_MODE_WINDOWED if DisplayServer.window_get_mode()==DisplayServer.WINDOW_MODE_FULLSCREEN else DisplayServer.WINDOW_MODE_FULLSCREEN); get_viewport().set_input_as_handled(); return
	if screen!="action" or game==null: return
	if event.is_action_pressed("ecos_pause"):
		panel="pause" if panel.is_empty() else ""; _disarm(); _show_interface(); get_viewport().set_input_as_handled(); return
	if not panel.is_empty(): return
	if game.intro:
		if event.is_action_pressed("ui_accept"): _next_intro()
		return
	if not game.dialog.is_empty():
		if event is InputEventKey and event.pressed and not event.echo and event.keycode>=KEY_1 and event.keycode<=KEY_5: _choose(event.keycode-KEY_0)
		return
	if not game.alive():
		if event.is_action_pressed("ui_accept"): game.respawn(); _disarm(); _show_interface()
		return
	for action in ["inventory","journal","map"]:
		if event.is_action_pressed("ecos_"+action): panel=action; _disarm(); _show_interface(); return
	if event.is_action_pressed("ecos_save"): _save_game()

func _notification(what: int):
	if what==NOTIFICATION_APPLICATION_FOCUS_OUT and screen=="action" and game!=null:
		panel="pause"; _disarm()
		if interface!=null: _show_interface()

func _disarm():
	armed=false
	if game!=null: game.clear_input()

func _released_controls() -> bool:
	for action in ["left","right","down","run","defend","jump","dash","light","heavy","special","ice","interact","potion","meditate","pad_power"]:
		if Input.is_action_pressed("ecos_"+action): return false
	return true

func _overlay_state() -> String:
	if screen!="action": return screen
	if not panel.is_empty(): return panel
	if game.intro: return "intro"
	if not game.dialog.is_empty(): return "dialog:"+game.dialog+":"+game.message
	if game.victory: return "ending"
	if not game.alive(): return "dead"
	return ""

func _sync_overlay():
	var key=_overlay_state()
	if key!=overlay_key: _show_interface()

func _clear_interface():
	for child in interface.get_children(): interface.remove_child(child); child.queue_free()

func _box(rect: Rect2,title_text: String) -> VBoxContainer:
	var panel_node=PanelContainer.new(); panel_node.position=rect.position; panel_node.size=rect.size; interface.add_child(panel_node)
	var style=StyleBoxFlat.new(); style.bg_color=Color(0.035,0.065,0.09,0.97); style.border_color=GOLD; style.set_border_width_all(1); style.set_corner_radius_all(12); panel_node.add_theme_stylebox_override("panel",style)
	var margins=MarginContainer.new(); margins.add_theme_constant_override("margin_left",24); margins.add_theme_constant_override("margin_right",24); margins.add_theme_constant_override("margin_top",20); margins.add_theme_constant_override("margin_bottom",20); panel_node.add_child(margins)
	var column=VBoxContainer.new(); column.add_theme_constant_override("separation",12); margins.add_child(column)
	if not title_text.is_empty(): _label(column,title_text,27,GOLD)
	return column

func _label(parent: Node,text: String,size: int=18,color: Color=TEXT) -> Label:
	var label=Label.new(); label.text=text; label.autowrap_mode=TextServer.AUTOWRAP_WORD_SMART; label.add_theme_font_size_override("font_size",size); label.add_theme_color_override("font_color",color); parent.add_child(label); return label

func _button(parent: Node,text: String,callback: Callable,disabled: bool=false) -> Button:
	var button=Button.new(); button.text=text; button.custom_minimum_size.y=44; button.disabled=disabled; parent.add_child(button); button.pressed.connect(callback); return button

func _show_interface():
	if interface==null: return
	_clear_interface(); overlay_key=_overlay_state()
	match screen:
		"menu": _menu_ui()
		"create": _creation_ui()
		"classic": _classic_ui()
		"action":
			if panel=="pause": _pause_ui()
			elif panel=="inventory": _inventory_ui()
			elif panel=="journal":
				var box=_box(Rect2(225,120,830,490),"Diário de missões")
				for line in game.journal(): _label(box,line,18)
				_button(box,"Fechar [Esc]",_close_panel)
			elif panel=="map":
				var box=_box(Rect2(230,110,820,520),"Conexões de Eldoria")
				_label(box,"Vila: acesso à Floresta.\nFloresta: Vila, Caverna e Ruínas.\nCaverna do Eco: resgate e memória opcionais.\nRuínas: atalho à Vila e acesso ao Santuário.\nSantuário: primeiro selo e passagem aos Canais.\nCanais: acesso ao Campanário Submerso.\nCampanário: segundo selo e passagem ao Arquivo.\nArquivo do Breu: terceiro selo e conclusão.",20)
				_button(box,"Fechar [Esc]",_close_panel)
			elif game.intro:
				var box=_box(Rect2(215,205,850,310),"A noite sem nomes")
				_label(box,PROLOGUE[mini(intro_page,2)],22)
				_button(box,"Continuar [Enter]",_next_intro).grab_focus()
			elif not game.dialog.is_empty():
				var box=_box(Rect2(170,230,940,420),"Ecos da jornada")
				_label(box,game.message,20)
				var options=game.options()
				for i in options.size(): _button(box,"%d   %s"%[i+1,options[i]],_choose.bind(i+1))
			elif game.victory:
				var box=_box(Rect2(230,205,820,350),"O Livro dos Nomes")
				_label(box,game.ending(),22); _button(box,"Voltar ao menu",_to_menu)
			elif not game.alive():
				var box=_box(Rect2(330,225,620,260),"O Véu chama")
				_label(box,"Você perdeu a batalha. Voltar ao último descanso custa 15% das moedas.",22)
				_button(box,"Voltar ao checkpoint [Enter]",func(): game.respawn(); _disarm(); _show_interface()).grab_focus()

func _menu_ui():
	var box=_box(Rect2(395,245,490,380),"A Guerra dos Treze Selos")
	_button(box,"Nova jornada · ação lateral",func(): classic_mode=false; screen="create"; _show_interface()).grab_focus()
	_button(box,"Continuar jornada",_continue_game,not FileAccess.file_exists(STORE.SAVE_PATH))
	_button(box,"Modo clássico · por turnos",func(): classic_mode=true; screen="create"; _show_interface())
	_button(box,"Importar progresso do Java",func(): selector.popup_centered_ratio(0.75))
	_button(box,"Sair",func(): get_tree().quit())
	if not notice.is_empty(): _label(box,notice,16,Color("ffcf8a"))

func _creation_ui():
	var box=_box(Rect2(275,120,730,500),"Escolha seu caminho")
	_label(box,"Modo clássico por turnos" if classic_mode else "Campanha de ação e plataforma",19)
	var classes=HBoxContainer.new(); classes.add_theme_constant_override("separation",16); box.add_child(classes)
	_button(classes,("✓ " if not selected_mage else "")+"Guerreiro · 120 vida",func(): selected_mage=false; _show_interface())
	_button(classes,("✓ " if selected_mage else "")+"Mago · 100 vida",func(): selected_mage=true; _show_interface())
	_label(box,"Guerreiro: 28 ataque, 10 defesa; gera fúria.\nMago: 22 ataque, 6 defesa; 60 mana.",19)
	var name_input=LineEdit.new(); name_input.text=player_name; name_input.max_length=40; name_input.placeholder_text="Nome do personagem"; name_input.custom_minimum_size.y=42; box.add_child(name_input); name_input.text_changed.connect(func(text): player_name=text)
	if not classic_mode:
		var check=CheckBox.new(); check.text="Dificuldade elevada"; check.button_pressed=difficult; check.toggled.connect(func(value): difficult=value); box.add_child(check)
	_button(box,"Iniciar jornada",_start_journey); _button(box,"Voltar",_to_menu)

func _start_journey():
	panel=""; intro_page=0; last_map=-1; camera_x=0
	if classic_mode: classic=CLASSIC.new(selected_mage,player_name); screen="classic"
	else: game=CAMPAIGN.new(selected_mage,player_name,difficult); game.save_requested=_save_game; screen="action"; _disarm()
	_show_interface()

func _continue_game():
	var loaded=STORE.read_data()
	if not loaded.ok: notice=loaded.error; _show_interface(); return
	game=STORE.restore(loaded.data)
	if game==null: notice="Não foi possível restaurar a jornada."; _show_interface(); return
	game.save_requested=_save_game; screen="action"; panel=""; last_map=-1; notice=""; _disarm(); _show_interface()

func _save_game() -> bool:
	if game==null: return false
	var error=STORE.write_data(game.export_data())
	if not error.is_empty(): game.message="Não foi possível salvar: "+error; return false
	return true

func _to_menu():
	if game!=null: game.clear_input()
	screen="menu"; panel=""; notice=""; _show_interface()

func _close_panel():
	panel=""; _disarm(); _show_interface()

func _next_intro():
	intro_page+=1
	if intro_page>=3: game.intro=false; _disarm()
	_show_interface()

func _choose(option: int):
	game.choose(option); _disarm(); _show_interface()

func _pause_ui():
	var box=_box(Rect2(385,140,510,470),"Jornada pausada")
	_button(box,"Continuar",_close_panel)
	_button(box,"Salvar progresso",func():
		if _save_game(): game.message="Progresso salvo."
		_close_panel())
	var difficulty=CheckBox.new(); difficulty.text="Dificuldade elevada"; difficulty.button_pressed=game.hard; difficulty.toggled.connect(func(value): game.hard=value); box.add_child(difficulty)
	var effects=CheckBox.new(); effects.text="Efeitos de combate"; effects.button_pressed=effects_enabled; effects.toggled.connect(func(value): effects_enabled=value); box.add_child(effects)
	_label(box,"Volume dos efeitos",17)
	var slider=HSlider.new(); slider.min_value=0; slider.max_value=1; slider.step=0.01; slider.value=volume; slider.value_changed.connect(func(value): volume=value); box.add_child(slider)
	_button(box,"Salvar e voltar ao menu",func():
		if _save_game(): _to_menu()
		else: _close_panel())

func _inventory_ui():
	var box=_box(Rect2(265,120,750,520),"Inventário · %d moedas"%game.coins)
	var scroll=ScrollContainer.new(); scroll.custom_minimum_size.y=325; box.add_child(scroll)
	var list=VBoxContainer.new(); list.size_flags_horizontal=Control.SIZE_EXPAND_FILL; scroll.add_child(list)
	for index in game.items.size():
		var item=game.items[index]
		_button(list,("[Equipada] " if index==game.equipped else "")+item.name+(" · +%d ataque"%item.value if item.type=="arma" else " · +%d vida"%item.value),func(): game.use_item(index); _show_interface())
	_label(box,game.message,16); _button(box,"Fechar [Esc]",_close_panel)

func _import_java(path: String):
	var loaded=STORE.read_java(path)
	if not loaded.ok: notice="Importação recusada: "+loaded.error; _show_interface(); return
	pending_import=loaded.data
	if FileAccess.file_exists(STORE.SAVE_PATH): confirmation.popup_centered()
	else: _commit_import()

func _commit_import():
	if pending_import.is_empty(): return
	var error=STORE.write_data(pending_import); pending_import={}
	notice="Progresso importado. Escolha Continuar jornada." if error.is_empty() else "Não foi possível importar: "+error
	_show_interface()

func _classic_ui():
	var box=_box(Rect2(100,145,1080,520),"Clássico · "+classic.ROOMS[classic.room])
	_label(box,"%s · NV %d · Vida %d/%d · %s %d · XP %d"%[classic.hero_name,classic.level,classic.hp,classic.max_hp,"Mana" if classic.mage else "Fúria",classic.resource,classic.xp],21)
	if not classic.enemy.is_empty(): _label(box,"%s · Vida %d/%d"%[classic.enemy.name,classic.enemy.hp,classic.enemy.max_hp],20,GOLD)
	_label(box,classic.log_text,22)
	if classic.state=="exploration": _button(box,"Avançar para a próxima sala",func(): classic.advance_room(); _show_interface())
	elif classic.state=="battle":
		var row=HBoxContainer.new(); row.add_theme_constant_override("separation",10); box.add_child(row)
		for spec in [["Atacar","light"],["Especial","special"],["Golpe de sangue","blood"],["Fugir","flee"]]: _button(row,spec[0],func(): classic.act(spec[1]); _show_interface())
		if classic.mage: _button(box,"Meditar (+30 mana; concede turno ao inimigo)",func(): classic.act("meditate"); _show_interface())
	else: _label(box,"O reino está salvo!" if classic.state=="victory" else "Sua jornada terminou.",27,GOLD)
	if classic.state not in ["defeat","victory"]:
		var scroll=ScrollContainer.new(); scroll.custom_minimum_size.y=110; box.add_child(scroll)
		var list=VBoxContainer.new(); list.size_flags_horizontal=Control.SIZE_EXPAND_FILL; scroll.add_child(list)
		for index in classic.inventory.size(): _button(list,"Usar poção (+30 vida)" if classic.inventory[index]=="pocao" else "Usar essência de mana",func(): classic.use_item(index); _show_interface())
	_button(box,"Voltar ao menu (clássico sem save)",_to_menu)

func _texture(path: String) -> Texture2D:
	if not textures.has(path):
		var full="res://assets/"+path
		textures[path]=load(full) if ResourceLoader.exists(full) else null
	return textures[path]

func _background(theme: String,offset: float):
	var path="ecos-v4/arquivo.jpg" if theme=="arquivo" else ("ecos-v4/campanario.jpg" if theme=="campanario" else "ecos-v2/floresta-distante.png")
	var texture=_texture(path)
	if texture!=null:
		var scroll=fmod(offset*0.14,1280)
		draw_texture_rect(texture,Rect2(-scroll,0,1280,720),false)
		if scroll>0: draw_texture_rect(texture,Rect2(1280-scroll,0,1280,720),false)
	if theme in ["caverna","arquivo"]: draw_rect(Rect2(0,0,1280,720),Color(0.01,0.015,0.05,0.35))

func _text(at: Vector2,text: String,size: int=18,color: Color=TEXT,width: float=1000):
	draw_string(font,at,text,HORIZONTAL_ALIGNMENT_LEFT,width,size,color)

func _window(rect: Rect2):
	draw_style_box(_window_style(),rect)

var cached_window_style: StyleBoxFlat
func _window_style() -> StyleBoxFlat:
	if cached_window_style==null:
		cached_window_style=StyleBoxFlat.new(); cached_window_style.bg_color=Color(0.025,0.05,0.075,0.90); cached_window_style.border_color=Color("85704d"); cached_window_style.set_border_width_all(1); cached_window_style.set_corner_radius_all(8)
	return cached_window_style

func _draw():
	if font==null: return
	draw_rect(Rect2(0,0,1280,720),INK)
	if screen=="action" and game!=null:
		_draw_world(); _draw_hud()
		if not _overlay_state().is_empty(): draw_rect(Rect2(0,0,1280,720),Color(0,0,0,0.55))
	else:
		_background("floresta",clock*14 if screen=="menu" else 0)
		draw_rect(Rect2(0,0,1280,720),Color(0.01,0.025,0.04,0.60))
		if screen=="menu":
			_text(Vector2(387,132),"ECOS DO VÉU",54,GOLD)
			_text(Vector2(421,185),"A Guerra dos Treze Selos",28)
		elif screen=="classic" and classic!=null:
			_text(Vector2(465,85),"MODO CLÁSSICO",34,GOLD)
			var hero_texture=_texture("sprites/mago.png" if classic.mage else "sprites/guerreiro.png")
			if hero_texture!=null: draw_texture_rect(hero_texture,Rect2(140,40,80,80),false)
			if not classic.enemy.is_empty():
				var enemy_texture=_texture("sprites/"+classic.enemy.type+".png")
				if enemy_texture!=null: draw_texture_rect(enemy_texture,Rect2(1060,40,80,80),false)
		elif screen=="create":
			_draw_hero(Vector2(170,400),false,0,int(clock*5)%8,1,2)
			_draw_hero(Vector2(1110,400),true,0,int(clock*5)%8,-1,2)

func _world(x: float,y: float) -> Vector2:
	return Vector2(x-camera_x,y+100)

func _draw_world():
	_background(game.map_data.theme,camera_x)
	for block in game.map_data.blocks:
		var left=block.x-camera_x
		if left+block.w<0 or left>1280: continue
		var rect=Rect2(_world(block.x,block.y),Vector2(block.w,block.h))
		draw_rect(rect,Color("3d4d46") if block.oneWay else Color("202d31"))
		draw_rect(Rect2(rect.position,Vector2(rect.size.x,5)),Color("63804a"))
		if not block.oneWay:
			for tile in range(int(maxf(left+8,-70)),int(minf(left+block.w,1350)),64): draw_rect(Rect2(tile,rect.position.y+13,52,20),Color("2c3b3e"))
	for point in game.map_data.points: _draw_point(point)
	for hazard in game.hazards:
		var y=490 if hazard.wait>0 else (375 if hazard.type=="tinta" else 430)
		draw_rect(Rect2(_world(hazard.x-hazard.width/2,y),Vector2(hazard.width,8 if hazard.wait>0 else 500-y)),Color(1,0.45,0.12,0.65) if hazard.wait>0 else Color(0.7,0.2,0.65,0.85))
	for enemy in game.enemies: _draw_enemy(enemy)
	_draw_player()
	for p in game.projectiles:
		var color=Color("ff6b23") if p.element=="fogo" else (Color("63e8ff") if p.element=="gelo" else (Color("e763ac") if p.hostile else Color("b4a1ff")))
		var at=_world(p.x,p.y)
		if effects_enabled: draw_circle(at,20,Color(color,0.18)); draw_circle(at,12,Color(color,0.25))
		draw_circle(at,7,color)
	if effects_enabled:
		for item in game.effects:
			var at=_world(item.x,item.y)-Vector2(30,(item.total-item.life)*35)
			_text(at,item.text,21,Color(Color("9aefb4") if item.kind=="cura" else TEXT,clampf(item.life/item.total,0,1)),220)

func _draw_point(point: Dictionary):
	var at=_world(point.x,point.y)
	if at.x< -250 or at.x>1530 or point.id=="irmao" and game.facts.has("tomas"): return
	if point.type in ["npc","loja"]:
		if game.map_data.id==0:
			draw_rect(Rect2(at-Vector2(105,170),Vector2(210,170)),Color("393d38"))
			draw_colored_polygon(PackedVector2Array([at+Vector2(-125,-165),at+Vector2(0,-265),at+Vector2(125,-165)]),Color("1c2b32"))
			for x in [-65,65]:
				draw_rect(Rect2(at+Vector2(x-15,-125),Vector2(30,48)),Color("efb74e"))
				if effects_enabled: draw_circle(at+Vector2(x,-100),48,Color(1,0.8,0.4,0.06))
		var id="mago" if point.id in ["lia","irmao"] else point.id
		var texture=_texture("ecos-v4/"+id+".png")
		if texture!=null: draw_texture_rect(texture,Rect2(at-Vector2(texture.get_width()/4.0,texture.get_height()/2.0),texture.get_size()/2.0),false)
	elif not game.facts.has(point.id) or point.type in ["saida","descanso","atalho"]:
		var color=Color("ffb050") if point.type=="descanso" else (Color("7bdf8c") if point.type=="coleta" else GOLD)
		if point.type=="descanso":
			draw_circle(at-Vector2(0,17),17,color)
			if effects_enabled: draw_circle(at-Vector2(0,17),50,Color(color,0.08))
		else: draw_rect(Rect2(at-Vector2(13,32),Vector2(26,32)),color)
	var near=game.nearby()
	if near.get("id","")==point.id or point.type in ["npc","loja","saida"]:
		_window(Rect2(at-Vector2(115,114),Vector2(230,60 if near.get("id","")==point.id else 34)))
		_text(at-Vector2(104,90),point.name,15,TEXT,215)
		if near.get("id","")==point.id: _text(at-Vector2(104,64),"[E / Y] Interagir",15,GOLD,215)

func _draw_enemy(enemy: Dictionary):
	if enemy.hp<=0 and enemy.death>=1: return
	var at=_world(enemy.body.center(),enemy.body.bottom())
	if at.x< -220 or at.x>1500: return
	var texture=_texture("ecos-v4/"+enemy.type+".png")
	if texture==null: return
	var alpha=1.0 if enemy.hp>0 else maxf(0,1-enemy.death)
	var tint=Color(1,0.6,0.6,alpha) if enemy.flash>0 else Color(1,1,1,alpha)
	draw_set_transform(at,0,Vector2(enemy.direction,1))
	draw_texture_rect(texture,Rect2(Vector2(-texture.get_width()/4.0,-texture.get_height()/2.0),texture.get_size()/2.0),false,tint)
	draw_set_transform(Vector2.ZERO)
	if enemy.hp>0:
		draw_rect(Rect2(at-Vector2(34,enemy.body.h+20),Vector2(68,5)),Color.BLACK)
		draw_rect(Rect2(at-Vector2(34,enemy.body.h+20),Vector2(68*float(enemy.hp)/enemy.max_hp,5)),Color("cc3347"))
		if enemy.state=="prepare": _text(at-Vector2(8,enemy.body.h+30),"!",30,GOLD)
		if enemy.boss:
			_window(Rect2(400,142,520,50)); _text(Vector2(414,166),enemy.name,19,GOLD,495)
			draw_rect(Rect2(414,178,492*float(enemy.hp)/enemy.max_hp,6),Color("d04a4d"))

func _draw_player():
	var body=game.hero; var row=0; var col=int(clock*5)%8
	if not game.alive(): row=3; col=7
	elif game.knockback>0: row=3; col=5
	elif game.dash>0: row=3; col=3
	elif game.attack_time>=0:
		row=2; var time=game.attack_time
		if game.mage: col=(6 if time<0.14 else 7) if not body.grounded else ((3 if time<0.08 else (4 if time<0.14 else (5 if time<0.30 else 3))) if game.special else (0 if time<0.08 else (1 if time<0.14 else (2 if time<0.30 else 0))))
		else: col=mini(7,(5 if game.combo==3 else (3 if game.combo==2 else 0))+(0 if time<0.12 else (1 if time<0.24 else 2)))
	elif game.input.defend or game.meditation_visual>0: row=3; col=4
	elif not body.grounded: row=3; col=0 if body.vy<0 else 1
	elif absf(body.vx)>12: row=1; col=int(clock*maxf(5,absf(body.vx)/22))%8
	var at=_world(body.center(),body.bottom()); var alpha=0.5 if game.invulnerable>0 and int(clock*16)%2==0 else 1.0
	var extra=game.attack_time>=0 and (game.heavy or game.special or not game.mage and game.combo==3)
	if extra:
		var texture=_texture("ecos-v4/mago-conjuracoes.png" if game.mage else "ecos-v4/guerreiro-golpes.png")
		var lane=0 if game.heavy or game.mage and game.element()=="fogo" else 1
		var frame=0 if game.attack_time<game.preparation()*0.5 else (1 if game.attack_time<game.preparation() else (2 if game.attack_time<game.active_end() else 3))
		draw_set_transform(at,0,Vector2(game.direction,1)); draw_texture_rect_region(texture,Rect2(-55,-107,110,110),Rect2(frame*220,lane*220,220,220),Color(1,1,1,alpha)); draw_set_transform(Vector2.ZERO)
	else: _draw_hero(at,game.mage,row,col,game.direction,1,alpha)
	if game.active_attack() and not game.mage and effects_enabled:
		var reach=145 if game.special else (112 if game.heavy else 84)
		draw_arc(at-Vector2(0,35),reach,-0.8 if game.direction>0 else 2.3,0.8 if game.direction>0 else 3.9,24,Color(1,0.8,0.4,0.7),5,true)
	if game.input.defend and game.energy>=15: draw_rect(Rect2(at+Vector2(game.direction*22-3,-56),Vector2(6,45)),Color(0.4,0.8,1,0.6))

func _draw_hero(at: Vector2,is_mage: bool,row: int,col: int,facing: int,multiplier: float,alpha: float=1):
	var atlas=atlases[1 if is_mage else 0]; var frame=atlas.frames[row*8+col]
	var texture=_texture("ecos-v2/"+atlas.name+"-atlas.png")
	if texture==null: return
	var scale_factor=atlas.scale*multiplier
	draw_set_transform(at,0,Vector2(facing*scale_factor,scale_factor))
	draw_texture_rect_region(texture,Rect2(-frame.anchorX,-frame.anchorY,frame.w,frame.h),Rect2(frame.x,frame.y,frame.w,frame.h),Color(1,1,1,alpha))
	draw_set_transform(Vector2.ZERO)

func _bar(at: Vector2,width: float,ratio: float,color: Color,label: String):
	draw_rect(Rect2(at,Vector2(width,15)),Color("202c36")); draw_rect(Rect2(at,Vector2(width*clampf(ratio,0,1),15)),color); _text(at+Vector2(5,13),label,13)

func _draw_hud():
	_window(Rect2(18,16,385,110))
	_text(Vector2(32,43),"%s · %s · NV %d"%[game.hero_name,"MAGO" if game.mage else "GUERREIRO",game.level],20,GOLD,360)
	_bar(Vector2(32,55),354,float(game.hp)/game.max_hp,Color("be304e"),"Vida %d/%d"%[game.hp,game.max_hp])
	_bar(Vector2(32,78),230,float(game.resource)/(60 if game.mage else 100),Color("4686ce") if game.mage else Color("cf873c"),("Mana " if game.mage else "Fúria ")+str(game.resource))
	_text(Vector2(275,91),"%d moedas"%game.coins,15,TEXT,120); _text(Vector2(32,115),"XP %d · Energia %d/100"%[game.xp,game.energy],14)
	_window(Rect2(928,16,334,100)); _text(Vector2(942,44),game.map_data.name,20,GOLD,310); _text(Vector2(942,76),game.objective(),15,TEXT,310)
	_window(Rect2(18,138,850,41)); _text(Vector2(31,165),game.message,15,TEXT,825)
	_window(Rect2(18,650,1244,53)); _text(Vector2(32,672),"A/D andar · Espaço pular · Shift esquivar/correr · J leve · F forte · K especial · U gelo · L defender",16,TEXT,1210)
	_text(Vector2(32,694),"E interagir · H poção · R meditar · I inventário · O diário · M mapa · Esc pausa · F5 salvar · F11 tela cheia",15,GOLD,1210)

func _play_sound(kind: String):
	if volume<=0: return
	if not sound_cache.has(kind):
		var bytes=PackedByteArray(); var samples=4800; bytes.resize(samples*2)
		var frequency={"magia":520.0,"cura":780.0,"dano":100.0,"dash":240.0}.get(kind,180.0)
		for index in samples:
			var t=index/24000.0; var envelope=1-index/float(samples)
			bytes.encode_s16(index*2,int(sin(TAU*(frequency*t+180*t*t))*envelope*envelope*6500))
		var audio=AudioStreamWAV.new(); audio.format=AudioStreamWAV.FORMAT_16_BITS; audio.mix_rate=24000; audio.data=bytes; sound_cache[kind]=audio
	speaker.stop(); speaker.stream=sound_cache[kind]; speaker.volume_db=linear_to_db(volume); speaker.play()

func _exit_tree():
	if is_instance_valid(speaker):
		speaker.stop(); speaker.stream=null
	sound_cache.clear()
